# Bài làm CinemaBox – Database + Backend

Họ tên: Nguyễn Văn Ánh
Mã sinh viên:
Lớp: CNTT4

## Pha 1 (không dùng AI)

Tự đánh dấu phần đã xong trước mốc 1 (chỉ để GV tham khảo, không thay cho kết quả chấm):

- [ ] I1  - [ ] I2  - [ ] I3  - [ ] Endpoint GET /api/showtimes/{id}
- [ ] F1  - [ ] F2  - [ ] F3  - [ ] API khách hàng (tạo, xem, danh sách, validate, lỗi)

Ghi chú (nếu có):

## Pha 2 (được dùng AI)

### Cách bạn chống bán vượt số ghế khi nhiều người đặt cùng lúc

Tôi để chính cơ sở dữ liệu quyết định bằng một câu lệnh nguyên tử: `UPDATE showtimes SET available_seats = available_seats - :qty WHERE id = :id AND available_seats >= :qty` (`ShowtimeRepository.decreaseSeatsIfEnough`). Trả về 1 dòng là trừ được ghế, trả về 0 dòng là hết ghế và ném 409 `NOT_ENOUGH_SEATS`. Câu lệnh kiểm tra và trừ trong cùng một bước nên không có khoảng hở "đọc số ghế rồi mới trừ" như kiểu `findById` rồi `setAvailableSeats`; dòng suất chiếu bị khoá tới khi giao dịch kết thúc, request khác chờ rồi đọc lại số ghế mới nhất. Tôi không dùng `synchronized`/lock trong Java vì chỉ đúng khi chạy một tiến trình, và không dùng `@Version` (khoá lạc quan) vì nhiều request đặt đồng thời sẽ bị xung đột và trả lỗi dù ghế vẫn còn, trái yêu cầu "còn đủ ghế thì phải đặt được". Lớp bảo vệ thứ hai là ràng buộc `CHECK (available_seats >= 0)` trong `schema.sql`, nên dù code sai cũng không thể lưu số ghế âm. Kiểm chứng bằng `BookingConcurrencyTest` (30 request cùng lúc vào suất 10 ghế, rồi kiểm tra các bất biến ghế/vé/payment_ref) và `BookingApiTest.csdlKhongChoPhepAvailableSeatsAm`.

### Cách bạn hoàn tác khi thanh toán lỗi

`BookingServiceImpl.create` chạy trong một `@Transactional` duy nhất theo thứ tự: trừ ghế, gọi `PaymentGateway.charge`, rồi mới lưu vé `CONFIRMED` kèm `payment_ref`. Khi cổng thanh toán ném `PaymentFailedException` (một `RuntimeException`), Spring rollback cả giao dịch: ghế đã trừ được hoàn lại và chưa có vé nào được ghi, rồi `GlobalExceptionHandler` trả 402 `PAYMENT_FAILED`. Tôi không "trừ ghế, nếu lỗi thì cộng lại bằng tay" vì trong lúc chờ, request khác có thể thấy ghế đang bị giữ và bị 409 oan; với rollback, dòng bị khoá tới lúc hoàn tác xong, request sau luôn thấy số ghế đúng. Số tiền cổng kiểm tra là số tiền sau giảm giá GOLD. Kiểm chứng bằng `thanhToanBiTuChoi_tra402_vaDuLieuDuocHoanTac` và `lanRequestBiTuChoiThanhToan_requestHopLeVanDatDuocHet`.

### Test bạn đã viết (tên lớp, tên test, mỗi test kiểm tra điều gì)

`BookingApiTest` (mức HTTP, mỗi test tự tạo khách và suất chiếu riêng, không phụ thuộc data.sql):

| Test | Kiểm tra |
|---|---|
| `datVeThanhCong_tra201_tinhTienDung_truGhe_luuVe` | Đặt thành công: 201, body đủ trường, `totalAmount` = giá x số vé, `paymentRef` bắt đầu `PAY-`, ghế bị trừ, có 1 vé trong CSDL |
| `khachGoldDuocGiam10PhanTram_lamTronXuongToiDong` | Khách GOLD giảm 10%, làm tròn xuống (33.333 -> 29.999) |
| `datDungBangSoGheConLai_duocPhepVaGheVeKhong` | Đặt đúng bằng số ghế còn lại thì được, ghế về 0; đặt tiếp mới bị 409 |
| `thieuTruongBatBuoc_tra400` | Thiếu từng trường (và thiếu cả 3): 400 `VALIDATION_FAILED`, không đổi ghế |
| `quantityNgoaiKhoang1Den10_tra400` | quantity 0, -1, 11 bị 400; 1 và 10 hợp lệ |
| `bodyKhongPhaiJsonHoacSaiKieu_tra400` | Body không phải JSON hoặc quantity là chữ: 400 `VALIDATION_FAILED` |
| `khachKhongTonTai_tra404_khongDoiDuLieu` | Khách không tồn tại: 404 `NOT_FOUND`, không đổi ghế, không có vé |
| `suatChieuKhongTonTai_tra404` | Suất chiếu không tồn tại: 404 `NOT_FOUND` |
| `khongDuGhe_tra409_vaKhongDoiDuLieu` | Không đủ ghế: 409 `NOT_ENOUGH_SEATS`, ghế giữ nguyên, không có vé |
| `thanhToanBiTuChoi_tra402_vaDuLieuDuocHoanTac` | **Thanh toán bị từ chối: 402 `PAYMENT_FAILED`, ghế giữ nguyên, không còn vé nào; sau đó vẫn đặt được bình thường** |
| `thanhToanBiTuChoi_khachGoldTinhTheoSoTienSauGiam` | Hạn mức được kiểm tra trên số tiền sau giảm giá (1.080.000 bị từ chối, 990.000 thành công) |
| `huyVe_thanhCong_traGhe_va200` | Huỷ vé: 200, status `CANCELLED`, trả đủ ghế |
| `huyVeLanHai_tra409InvalidState_vaKhongTraGheHaiLan` | Huỷ vé đã huỷ: 409 `INVALID_STATE`, ghế không bị cộng lần hai |
| `huyVeKhongTonTai_tra404` | Huỷ vé không tồn tại: 404 `NOT_FOUND` |
| `csdlKhongChoPhepAvailableSeatsAm` | Ràng buộc CHECK trong CSDL từ chối `available_seats = -1` |

`BookingConcurrencyTest` (nhiều luồng cùng xuất phát, sau đó kiểm tra bất biến: ghế không âm, ghế ban đầu = ghế còn lại + tổng vé CONFIRMED, vé CONFIRMED nào cũng có `payment_ref`):

| Test | Kiểm tra |
|---|---|
| `nhieuNguoiDatCungLuc_khongBanVuotSoGhe` | 30 request x 1 vé vào suất 10 ghế: đúng 10 request 201, 20 request 409, ghế về 0 |
| `datNhieuVeMotLan_khongBanVuotKhiTranhGhe` | 12 request x 3 vé vào suất 10 ghế: đúng 3 request thành công, còn 1 ghế |
| `lanRequestBiTuChoiThanhToan_requestHopLeVanDatDuocHet` | Lẫn 10 request hợp lệ (1 vé) với 12 request bị cổng từ chối (2 vé): cả 10 request hợp lệ đều 201 (không bị 409 oan), request còn lại chỉ là 402 hoặc 409, dữ liệu vẫn đúng |
| `huyCungMotVeDongThoi_chiMotRequestThangVaGheTraDungMotLan` | 6 request huỷ cùng một vé: đúng 1 request 200, 5 request 409, ghế chỉ được trả một lần |

### Nhật ký dùng AI

| # | Bạn hỏi AI điều gì | AI gợi ý gì | Bạn giữ / sửa / bỏ, vì sao |
|---|---|---|---|
| 1 | Hoàn thiện mục 4.3 (API đặt vé, đúng khi đồng thời, test, phần nâng cao) dựa trên project có sẵn | Controller -> service -> repository như `MovieController`; `BookingService` là interface, `BookingServiceImpl` chạy trong một `@Transactional`; DTO dạng `record` có `@Valid`; thêm các `@ExceptionHandler` vào `GlobalExceptionHandler` | Giữ bố cục theo mẫu của đề. Giữ `record` vì ngắn gọn và Spring Boot 3 hỗ trợ validation trên record. |
| 2 | Cách chống bán vượt ghế khi nhiều request đồng thời | Ba hướng: (a) `synchronized`/lock trong Java, (b) `@Version` khoá lạc quan, (c) `UPDATE ... WHERE available_seats >= :qty` nguyên tử, thêm `CHECK (available_seats >= 0)` làm lớp bảo vệ thứ hai | Bỏ (a): chỉ đúng khi một tiến trình và không bảo vệ dữ liệu. Bỏ (b): request hợp lệ bị xung đột sẽ bị từ chối dù ghế còn, trái 4.3.2. Chọn (c). Kiểm chứng: `BookingConcurrencyTest` và test ràng buộc CHECK (ghi kết quả chạy ở mục dưới). |
| 3 | Cách hoàn tác khi thanh toán lỗi | Trừ ghế -> `charge` -> lưu vé trong cùng một giao dịch, để rollback tự hoàn tác; phương án khác là trừ ghế ở giao dịch riêng rồi "cộng lại" khi lỗi | Chọn rollback. Bỏ phương án cộng lại vì có khoảng thời gian ghế bị giữ tạm, request khác có thể bị 409 oan. Kiểm chứng: `thanhToanBiTuChoi_tra402_vaDuLieuDuocHoanTac` và test đồng thời lẫn request bị từ chối. |
| 4 | Viết test đồng thời lẫn request bị thanh toán từ chối | Bản đầu giả định mọi request 2 vé đều trả 402 | Sửa: request 2 vé đến lúc chỉ còn 1 ghế sẽ nhận 409 (hết ghế thật sự, không gọi cổng thanh toán), nên test chấp nhận 402 hoặc 409 cho nhóm này, còn nhóm hợp lệ bắt buộc 100% là 201. |
| 5 | Test và dữ liệu có phụ thuộc data.sql không | Mỗi test tự tạo khách, phim, phòng, suất chiếu riêng (`BookingTestData`) | Giữ: đề nói bộ chấm dùng dữ liệu khác cùng cấu trúc, nên test không được dựa vào id hay số ghế trong data.sql. |

Kết quả chạy `mvn test` trên máy tôi: (điền sau khi chạy: số test, xanh/đỏ, chạy lại vài lần để chắc test đồng thời ổn định)
