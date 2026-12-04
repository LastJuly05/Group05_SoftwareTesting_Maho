# Group05 — Software Testing Maho

## Project Overview

Repository này lưu trữ tài liệu, test cases và test scripts của Nhóm 05 trong môn Kiểm thử phần mềm. Dự án tập trung vào phân tích chức năng, viết test case, tự động hóa kiểm thử và tạo báo cáo kết quả cho website thương mại điện tử Maho Commerce.

Các nội dung chính:

- Phân tích yêu cầu và thiết kế test case theo từng chức năng.
- Tự động hóa kiểm thử bằng Playwright, Selenium, Katalon Studio và pytest.
- Quản lý dữ liệu test bằng Excel.
- Tổng hợp kết quả chạy test, screenshot và báo cáo HTML.

## Website được kiểm thử

- **Maho Commerce:** https://demo.mahocommerce.com/
- **Địa chỉ admin:** https://demo.mahocommerce.com/admin2941834/dashboard/index/key/85f6fec80f980775ed6b6f4eda3e72f2/

Website cần tài khoản và quyền truy cập phù hợp để chạy các kịch bản quản trị. Một số test case có thể phụ thuộc dữ liệu demo hoặc cấu hình hiện tại của trang.

## Danh sách thành viên

| STT | MSSV | Họ và tên | Vai trò |
|---:|---|---|---|
| 1 | 23130270 | Lương Hoài Sang | Thành viên |
| 2 | 23130062 | Nguyễn Khánh Dinh | Thành viên |
| 3 | 23130141 | Nguyễn Tuấn Kha | Thành viên |
| 4 | 23130072 | Nguyễn Tấn Dũng | Thành viên |
| 5 | 23130035 | Đoàn Huy Cường | Thành viên |

## Công nghệ và công cụ sử dụng

| Công nghệ / công cụ | Mục đích |
|---|---|
| HTML / JavaScript / TypeScript | Kiểm thử giao diện và script Playwright |
| Groovy | Viết automation script bằng Katalon Studio |
| Python / pytest | Viết và chạy automation test bằng Selenium/pytest |
| Playwright | Kiểm thử end-to-end trên trình duyệt |
| Selenium WebDriver | Tự động hóa tương tác trình duyệt |
| Katalon Studio | Thiết kế và chạy test automation |
| JUnit / TestNG | Framework kiểm thử theo từng môi trường |
| Excel (.xlsx) | Lưu trữ test case, dữ liệu test và kết quả |
| Git / GitHub | Quản lý mã nguồn và phân công công việc |

## Cấu trúc thư mục

```text
Group05_SoftwareTesting_Maho/
├── README.md
├── CauHinhTongHopChoScript/                     # Project Katalon Studio tổng hợp cả 5 thành viên (ASM8 & ASM9)
│   ├── Group05_Maho.prj
│   ├── Include/scripts/groovy/maho/MahoHelper.groovy
│   ├── Test Cases/
│   └── Test Suites/TS_Group05_All.ts
├── test-cases/                                   # Tài liệu Test Case (.xlsx) và README của nhóm
│   ├── Group05_MahoCommerce/                     # Test case chung của toàn nhóm
│   ├── Group05_23130270_LuongHoaiSang/
│   ├── Group05_23130062_NguyenKhanhDinh/
│   ├── Group05_23130141_NguyenTuanKha/
│   ├── Group05_23130072_NguyenTanDung/
│   └── Group05_23130035_DoanHuyCuong/
└── test-script/                                  # Automation script gốc & HTML report của từng thành viên
    ├── Group5_23130270_LuongHoaiSang_Script/     # Katalon Groovy (.groovy)
    ├── Group5_23130035_DoanHuyCuong_Script/      # Groovy ASM7 + Playwright TS (ASM8)
    ├── Group5_23130062_NguyenKhanhDinh_Script/   # Groovy ASM7 + Playwright TS (CN1..CN3)
    ├── Group5_23130072_NguyenTanDung_Script/     # Playwright JS (.spec.js)
    └── Group5_23130141_NguyenTuanKha_Script/     # Python / pytest-playwright (.py)
```

Thư mục mỗi thành viên:

- `test-cases/Group05_<MSSV>_<HoTen>/`: File Excel test case (`.xlsx`) và `README.md`.
- `test-script/Group5_<MSSV>_<HoTen>_Script/`: Toàn bộ source code script automation (`.groovy`, `.js`, `.ts`, `.py`) và HTML report của thành viên đó.
- `CauHinhTongHopChoScript/`: Bộ tổng hợp chạy chung toàn nhóm trên **Katalon Studio** (`TS_Group05_All`).

## Hướng dẫn cài đặt và cấu hình

### Yêu cầu chung

- Git.
- Node.js 18 trở lên.
- Java JDK 11 trở lên nếu sử dụng Katalon/Groovy hoặc Selenium Java.
- Python 3.10 trở lên nếu chạy pytest.
- Google Chrome hoặc Chromium.
- Internet để truy cập website Maho demo.

### Clone repository

```bash
git clone https://github.com/LastJuly05/Group05_SoftwareTesting_Maho.git
cd Group05_SoftwareTesting_Maho
git checkout dev
```

### Cài đặt Playwright

Cài đặt cho từng thư mục có `package.json`:

```bash
cd test-script/Group5_23130072_NguyenTanDung_Script
npm install
npx playwright install chromium
```

Hoặc với bộ Playwright của Đoàn Huy Cường:

```bash
cd test-script/Group5_23130035_DoanHuyCuong_Script/23130035_DoanHuyCuong_ASM8
npm install
npx playwright install chromium
```

### Cài đặt Python và pytest

```bash
cd test-script/Group5_23130141_NguyenTuanKha_Script
python -m pip install pytest pytest-playwright pytest-html
python -m playwright install chromium
```

### Cấu hình kiểm thử

- Kiểm tra URL base trong file `playwright.config.js` hoặc `playwright.config.ts` trước khi chạy.
- Cập nhật tài khoản, mật khẩu, dữ liệu test và CSS/XPath trong script nếu website demo thay đổi.
- Không commit credential thật hoặc dữ liệu nhạy cảm.
- Một số test data demo có thể hết hạn; kiểm tra lại trên website trước khi chạy.

## Hướng dẫn chạy Test Scripts của từng thành viên

### Nguyễn Tấn Dũng

Thư mục: `test-script/Group5_23130072_NguyenTanDung_Script`

```bash
cd test-script/Group5_23130072_NguyenTanDung_Script
npm install
npx playwright install chromium
npx playwright test
```

Chạy một file cụ thể:

```bash
npx playwright test 23130072_NguyenTanDung_Maho.spec.js
```

Mở report HTML:

```bash
npx playwright show-report
```

### Đoàn Huy Cường

Thư mục: `test-script/Group5_23130035_DoanHuyCuong_Script/23130035_DoanHuyCuong_ASM8`

```bash
cd test-script/Group5_23130035_DoanHuyCuong_Script/23130035_DoanHuyCuong_ASM8
npm install
npx playwright install chromium
npx playwright test
```

Chạy từng file:

```bash
npx playwright test tests/categories.spec.ts
npx playwright test tests/orders.spec.ts
npx playwright test tests/products.spec.ts
```

### Nguyễn Tuấn Kha

Thư mục: `test-script/Group5_23130141_NguyenTuanKha_Script`

```bash
cd test-script/Group5_23130141_NguyenTuanKha_Script
python -m pytest -v --html=report.html --self-contained-html
```

Nếu chỉ chạy file test:

```bash
python -m pytest -v 23130141_NguyenTuanKha_test.py --html=report.html --self-contained-html
```

### Lương Hoài Sang

Thư mục: `test-script/Group5_23130270_LuongHoaiSang_Script` (và bản tổng hợp trong `CauHinhTongHopChoScript/`)

Import các file `.groovy` vào Katalon Studio:

1. Mở Katalon Studio.
2. Chọn **File → Open Project**, chọn thư mục `CauHinhTongHopChoScript`.
3. Chạy `Test Suites/TS_Group05_All` hoặc `Test Suites/TS_23130270_LuongHoaiSang`.

Các script gốc:

- `23130270_LuongHoaiSang_ASM7.groovy`
- `23130270_LuongHoaiSang_ASM8.groovy`
- `23130270_LuongHoaiSang_ASM9.groovy`

### Nguyễn Khánh Dinh

Thư mục: `test-script/Group5_23130062_NguyenKhanhDinh_Script`

- Script Groovy: `23130062_NguyenKhanhDinh_ASM7.groovy`.
- Playwright: `CN1.spec.ts`, `CN2.spec.ts`, `CN3.spec.ts` (đã chuyển đổi sang Katalon Groovy trong `CauHinhTongHopChoScript/`).

## Hướng dẫn chạy toàn bộ Test Suite

### Chạy tập trung toàn nhóm bằng Katalon Studio (`CauHinhTongHopChoScript/`)

1. Mở **Katalon Studio** → **File → Open Project** → chọn thư mục `CauHinhTongHopChoScript`.
2. Mở `Test Suites/TS_Group05_All` → chọn **Chrome** → bấm **Run**.
3. Xem kết quả tại `CauHinhTongHopChoScript/Evidence/LIVE_REPORT.html` và tab **Reports**.

### Chạy riêng từng công cụ gốc

```bash
cd test-script/Group5_23130072_NguyenTanDung_Script
npx playwright test

cd ../Group5_23130035_DoanHuyCuong_Script/23130035_DoanHuyCuong_ASM8
npx playwright test

cd ../../Group5_23130141_NguyenTuanKha_Script
python -m pytest -v --html=report.html --self-contained-html
```

## Hướng dẫn xem Test Reports và Screenshots

### HTML report trong repository

Các report hiện có có thể mở trực tiếp bằng trình duyệt:

- `test-script/Group5_23130072_NguyenTanDung_Script/report.html`
- `test-script/Group5_23130072_NguyenTanDung_Script/report-retest.html`
- `test-script/Group5_23130141_NguyenTuanKha_Script/report.html`
- `test-script/Group5_23130270_LuongHoaiSang_Script/report.html`

### Tạo và xem Playwright report

Sau khi chạy Playwright:

```bash
npx playwright show-report
```

Playwright cũng có thể tạo report HTML bằng lệnh:

```bash
npx playwright test --reporter=html
npx playwright show-report
```

Các screenshot/video/trace thường nằm trong `test-results/`, hoặc được lưu khi test thất bại tùy cấu hình trong `playwright.config.js` / `playwright.config.ts`.

### Xem pytest report và screenshot

Chạy pytest kèm report:

```bash
python -m pytest -v --html=report.html --self-contained-html
```

Sau đó mở `report.html` bằng trình duyệt. Với cấu hình hiện tại, khi test thất bại screenshot có thể được lưu trong thư mục `screenshots/` và đính kèm vào report HTML.

### Xem báo cáo Allure/Katalon

- Với Katalon: mở **Reports** trong giao diện Katalon Studio để xem log, screenshot và video (nếu đã bật).
- Mở file `report.html` bằng cách double-click hoặc bằng `Live Server` trong VS Code.

## Test Data

Các file test case `.xlsx` nằm trong từng thư mục thành viên. Hãy kiểm tra sheet test data trước khi chạy automation để đảm bảo dữ liệu không bị trùng, đã hết hạn hoặc không còn tồn tại trên website demo.
