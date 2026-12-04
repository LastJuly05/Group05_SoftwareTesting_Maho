# Group 05 - Unified Katalon Studio Project (MahoCommerce ASM8 & ASM9)

Project tổng hợp toàn bộ script Automation Test **ASM8** và **ASM9 (Defect Probes)** của 5 thành viên Nhóm 5 sang **Katalon Studio (Groovy + WebUI/Selenium)** để chạy tập trung trên 1 ứng dụng duy nhất.

## Danh sách Test Cases & Test Suites

| Thành viên | MSSV | Ngôn ngữ gốc | Test Cases trong Katalon | Số lượng TC |
|---|---|---|---|---|
| Lương Hoài Sang | 23130270 | Katalon Groovy | `23130270_LuongHoaiSang/TC_ASM8_StaticBlocks_Polls_Widgets` | 60 |
| Lương Hoài Sang | 23130270 | Katalon Groovy (ASM9) | `23130270_LuongHoaiSang/TC_ASM9_DefectProbes` | 24 |
| Đoàn Huy Cương | 23130035 | TypeScript (Playwright) | `23130035_DoanHuyCuong/TC_ASM8_Categories`, `Orders`, `Products` | 82 (27+27+28) |
| Nguyễn Khánh Dinh | 23130062 | TypeScript (Playwright) | `23130062_NguyenKhanhDinh/TC_ASM8_CMS_Pages`, `SearchTerms`, `GiftCards` | 88 (28+30+30) |
| Nguyễn Tấn Dũng | 23130072 | JavaScript (Playwright) | `23130072_NguyenTanDung/TC_ASM8_CustomerGroups`, `CustomerReviews`, `NewsletterTemplates` | 87 (29+29+29) |
| Nguyễn Tuấn Kha | 23130141 | Python (pytest-playwright) | `23130141_NguyenTuanKha/TC_ASM8_Customers`, `PriceRules` | 43 (15+28) |
| **Tổng cộng** | | | **13 Test Case modules** | **384 test cases** |

### Test Suites sẵn có
- `Test Suites/TS_Group05_All` — Chạy toàn bộ **ASM8 + ASM9** của cả 5 thành viên (384 test cases).
- `Test Suites/TS_Group05_ASM8_Only` — Chỉ chạy **ASM8** của cả 5 thành viên (360 test cases).
- Test Suite riêng từng thành viên:
  - `TS_23130270_LuongHoaiSang`
  - `TS_23130035_DoanHuyCuong`
  - `TS_23130062_NguyenKhanhDinh`
  - `TS_23130072_NguyenTanDung`
  - `TS_23130141_NguyenTuanKha`

## Cách mở và chạy trên Katalon Studio 11.7.0

1. Mở **Katalon Studio**.
2. Chọn **File → Open Project**, trỏ tới thư mục:
   `cauhinhchaytonghop` (chứa file `Group05_Maho.prj`).
3. (Tuỳ chọn) Kiểm tra URL/tài khoản trong **Profiles → default** (`ADMIN_URL`, `ADMIN_USER`, `ADMIN_PASS`).
4. Mở `Test Suites/TS_Group05_All` (hoặc Test Suite của từng thành viên), chọn trình duyệt **Chrome** trên thanh Run rồi bấm **Run**.
5. Xem kết quả chi tiết:
   - Trên tab **Log Viewer / Reports** của Katalon Studio.
   - Mở trực tiếp [`Evidence/LIVE_REPORT.html`](Evidence/LIVE_REPORT.html) trên trình duyệt để theo dõi **live dashboard** (tự cập nhật mỗi 3 giây khi đang chạy, lọc PASS/FAIL, xem trace các bước trước khi lỗi, cảnh báo bước chậm hoặc vòng lặp, và ảnh chụp màn hình).
   - Theo dõi tiến độ thời gian thực qua `Evidence/ACTIVE_RUN.lock` và `Evidence/RUN_PROGRESS.log` (cùng bảng HUD ở góc dưới trái cửa sổ Chrome).

