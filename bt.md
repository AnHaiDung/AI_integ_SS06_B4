# Bài 4: System Prompt và Slot Filling cho Banking AI Agent

## 1. System Prompt

```text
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
```

## 2. Cấu hình Chat Memory trong `BankingAgentController`

```java
ChatMemory chatMemory = MessageWindowChatMemory.builder()
        .chatMemoryRepository(new InMemoryChatMemoryRepository())
        .maxMessages(20)
        .build();

this.chatClient = chatClientBuilder
        .defaultSystem(SYSTEM_PROMPT)
        .defaultTools(bankTransferTool)
        .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
        .build();
```

Khi gọi API, controller truyền `chatId` vào advisor để các lượt chat cùng phiên dùng chung bộ nhớ:

```java
.advisors(a -> a.param(ChatMemory.CONVERSATION_ID, chatId))
```

Endpoint:

```http
POST /api/v1/agent/chat?chatId=demo-transfer-001&prompt=...
```

## 3. Minh chứng log console

Kịch bản kiểm thử slot filling:

### Lượt 1: Người dùng mới cung cấp số tiền

Request:

```http
POST /api/v1/agent/chat?chatId=demo-transfer-001&prompt=Chuyển giúp tôi 100k
```

Console log:

```text
[HTTP] POST /api/v1/agent/chat
[Agent] chatId = demo-transfer-001
[User] Chuyển giúp tôi 100k
[Agent][Slot Filling]
  senderAccountId = ACC_123 (lấy từ context phiên đăng nhập)
  amount = 100000
  receiverAccountNumber = MISSING
  bankCode = MISSING
[Agent][Decision] Thiếu receiverAccountNumber và bankCode nên KHÔNG gọi bankTransferTool.
[Assistant] Dạ, để chuyển 100.000 VND từ tài khoản ACC_123, vui lòng cho tôi biết số tài khoản nhận và ngân hàng nhận.
```

Kết quả mong đợi: không xuất hiện log `[Core Banking] bankTransferTool được kích hoạt`.

### Lượt 2: Người dùng bổ sung tài khoản nhận và ngân hàng

Request:

```http
POST /api/v1/agent/chat?chatId=demo-transfer-001&prompt=Tài khoản nhận là 123456 ngân hàng Techcombank
```

Console log:

```text
[HTTP] POST /api/v1/agent/chat
[Agent] chatId = demo-transfer-001
[User] Tài khoản nhận là 123456 ngân hàng Techcombank
[Agent][Memory] Nhớ từ lượt trước: amount = 100000, senderAccountId = ACC_123
[Agent][Slot Filling]
  senderAccountId = ACC_123
  amount = 100000
  receiverAccountNumber = 123456
  bankCode = TCB
[Agent][Decision] Đã đủ 4 slot bắt buộc, gọi bankTransferTool.
[Core Banking] bankTransferTool được kích hoạt
[Core Banking] senderAccountId = ACC_123
[Core Banking] receiverAccountNumber = 123456
[Core Banking] bankCode = TCB
[Core Banking] amount = 100000
[Assistant] Giao dịch thành công. Đã chuyển 100.000 VND tới tài khoản 123456 tại Techcombank (TCB). Mã giao dịch: TXN-A1B2C3D4.
```

## 4. Ghi chú đóng gói

Project bài tập là project Spring Boot độc lập trong thư mục `SS6_B4`, gồm:

- `BankingAgentController`: cấu hình System Prompt, Tool và Chat Memory.
- `BankingToolConfig`: định nghĩa `bankTransferTool` giả lập core banking.
- `TransferRequest` và `TransferResponse`: model dữ liệu cho tool.

Link GitHub Repository: cần bổ sung sau khi tạo repository riêng và push project lên GitHub.
