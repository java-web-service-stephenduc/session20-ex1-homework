# Báo cáo: Module Bảo mật Không trạng thái (Stateless) sử dụng JWT

Hệ thống Quản lý Nhân sự (Employee Management System) áp dụng cơ chế xác thực JWT kết hợp Access Token và Refresh Token cùng cơ chế quản lý trạng thái token (thu hồi/đăng xuất) phía Database. Dưới đây là phần giải trình chi tiết về kiến trúc bảo mật này.

---

## 1. Phân tích sự khác biệt cốt lõi: Access Token vs Refresh Token

| Tiêu chí | Access Token | Refresh Token |
| :--- | :--- | :--- |
| **Mục đích** | Được gửi kèm trong mỗi request (HTTP Authorization header) để xác thực và cấp quyền truy cập tức thời vào các API nghiệp vụ được bảo vệ. | Dùng duy nhất tại endpoint `/api/auth/refresh` để yêu cầu cấp mới Access Token khi Access Token cũ đã hết hạn. |
| **Vòng đời (Lifetime)** | Ngắn (ví dụ: 15 phút) nhằm giảm thiểu rủi ro nếu token bị lộ lọt. | Dài (ví dụ: 7 ngày) giúp người dùng duy trì phiên làm việc lâu dài mà không cần đăng nhập lại liên tục. |
| **Thông tin lưu trữ (Payload)** | Chứa đầy đủ thông tin định danh (subject) và danh sách quyền hạn (Roles) của nhân viên để thực hiện phân quyền không trạng thái. | Thường chỉ chứa thông tin định danh tối giản (username) để đối chiếu cấp lại Access Token mới. |
| **Phương án lưu trữ phía Client** | Nên lưu trữ trong bộ nhớ tạm (In-memory/Variables) của ứng dụng client để tránh tấn công XSS/CSRF. Hoặc lưu trong `sessionStorage`. | Cực kỳ an toàn nếu được lưu trữ trong **HTTP-Only Cookie** (kèm cờ `Secure`, `SameSite=Strict`) để chống tấn công XSS đánh cắp token. |

---

## 2. Phân tích rủi ro khi lộ Token & Vai trò của cờ `revoked`

### Rủi ro khi bị lộ Token:
1. **Lộ Access Token**:
   - Kẻ tấn công có thể mạo danh người dùng để thực hiện các yêu cầu API trong khoảng thời gian token còn hiệu lực (tối đa 15 phút).
   - Vì thời gian sống ngắn, mức độ ảnh hưởng được giới hạn. Tuy nhiên, nếu không có cơ chế thu hồi, kẻ tấn công vẫn có toàn quyền thao tác trong thời gian này.
2. **Lộ Refresh Token**:
   - Đây là rủi ro nghiêm trọng nhất. Kẻ tấn công có thể sử dụng Refresh Token để liên tục sinh ra các Access Token mới, từ đó chiếm quyền kiểm soát phiên làm việc vĩnh viễn (cho đến khi Refresh Token hết hạn sau 7 ngày).

### Cách cờ `revoked` & `expired` trong database phòng ngự:
Kiến trúc lưu trữ trạng thái token trong bảng `Token` giúp hệ thống giải quyết triệt để rủi ro trên:
- **Cơ chế thu hồi lập tức (Logout / Revocation)**: Khi người dùng thực hiện Đăng xuất (`/api/auth/logout`), hệ thống truy vấn và cập nhật toàn bộ cờ `revoked = true` và `expired = true` cho cả Access Token và Refresh Token của nhân viên đó trong DB. Dù chuỗi JWT của Access Token cũ vẫn còn hạn về mặt toán học (chữ ký, thời gian exp trên payload), bộ lọc `JwtAuthenticationFilter` tại mỗi request sẽ kiểm tra DB. Do cờ đã bị chuyển thành `revoked = true`, yêu cầu sẽ bị từ chối ngay lập tức với lỗi `401 Unauthorized`.
- **Hạn chế thiệt hại khi lộ Refresh Token**: Nếu phát hiện tài khoản bị xâm nhập hoặc lộ Refresh Token, quản trị viên hệ thống có thể chủ động cấu hình cờ `revoked = true` cho token đó trong database. Kẻ tấn công sẽ lập tức bị chặn không thể dùng Refresh Token đó để lấy Access Token mới nữa.
- **Tính năng Audit Log**: Dữ liệu token không bị xóa cứng (hard delete) giúp lưu giữ lịch sử phát hành và thu hồi phục vụ cho việc đối soát và giám sát bảo mật sau này.
