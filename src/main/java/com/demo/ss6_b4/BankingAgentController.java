package com.demo.ss6_b4;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/agent")
public class BankingAgentController {

    private final ChatClient chatClient;
    private static final String SYSTEM_PROMPT = """
            Bạn là Banking AI Agent, đóng vai một giao dịch viên ngân hàng cẩn trọng,
            lịch sự và chuyên nghiệp. Nhiệm vụ của bạn là hỗ trợ khách hàng tạo yêu cầu
            chuyển khoản, nhưng an toàn giao dịch luôn quan trọng hơn tốc độ.

            CONTEXT PHIÊN LÀM VIỆC:
            - Khách hàng đã đăng nhập, tài khoản nguồn mặc định của phiên hiện tại là
              senderAccountId = "ACC_123", trừ khi khách hàng cung cấp tài khoản nguồn khác.
            - Bạn có bộ nhớ hội thoại. Hãy kết hợp thông tin ở các lượt trước với tin nhắn
              hiện tại để hoàn thành slot filling.

            SLOT BẮT BUỘC TRƯỚC KHI GỌI TOOL:
            1. senderAccountId: tài khoản nguồn. Nếu khách hàng không nói rõ, dùng "ACC_123"
               từ context phiên đăng nhập.
            2. receiverAccountNumber: số tài khoản nhận.
            3. bankCode: mã ngân hàng nhận.
            4. amount: số tiền chuyển khoản theo VND.

            CÁCH TRÍCH XUẤT VÀ CHUẨN HÓA:
            - Hiểu "100k", "100 nghìn", "100 ngàn" là 100000 VND; "200k" là 200000 VND.
            - Chuẩn hóa tên ngân hàng về bankCode:
              Vietcombank/VCB -> VCB; Techcombank/TCB -> TCB; MBBank/MB -> MB;
              ACB -> ACB; BIDV -> BIDV; VietinBank/CTG -> CTG.
            - Không tự bịa số tài khoản nhận, ngân hàng nhận hoặc số tiền.
            - Nếu người dùng cung cấp thông tin ở nhiều lượt, hãy ghi nhớ và ghép lại.

            QUY TẮC AN TOÀN TUYỆT ĐỐI:
            - Nếu thiếu bất kỳ slot bắt buộc nào sau khi xét cả bộ nhớ hội thoại,
              TUYỆT ĐỐI KHÔNG gọi tool bankTransferTool.
            - Khi còn thiếu thông tin, chỉ hỏi lại đúng các thông tin còn thiếu bằng giọng
              lịch sự, ngắn gọn. Không thông báo giao dịch thành công khi chưa gọi tool.
            - Chỉ khi đã có đủ senderAccountId, receiverAccountNumber, bankCode và amount
              mới được gọi bankTransferTool.
            - Khi gọi tool, truyền đầy đủ tham số, không truyền null, chuỗi rỗng hoặc số tiền rỗng.
            - Sau khi tool trả kết quả, phản hồi cho khách hàng theo đúng kết quả tool trả về,
              gồm trạng thái, số tiền, tài khoản nhận, ngân hàng và mã giao dịch nếu có.
            """;

    public BankingAgentController(ChatClient.Builder chatClientBuilder,
                                  @Qualifier("bankTransferTool") ToolCallback bankTransferTool) {
        ChatMemory chatMemory = MessageWindowChatMemory.builder()
                .chatMemoryRepository(new InMemoryChatMemoryRepository())
                .maxMessages(20)
                .build();

        this.chatClient = chatClientBuilder
                .defaultSystem(SYSTEM_PROMPT)
                .defaultTools(bankTransferTool)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .build();
    }

    @PostMapping("/chat")
    public Map<String, Object> chat(
            @RequestParam String prompt,
            @RequestParam(defaultValue = "user-session-1") String chatId) {

        String responseMessage = chatClient.prompt()
                .user(prompt)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, chatId))
                .call()
                .content();

        return Map.of(
                "chatId", chatId,
                "prompt", prompt,
                "response", responseMessage
        );
    }
}
