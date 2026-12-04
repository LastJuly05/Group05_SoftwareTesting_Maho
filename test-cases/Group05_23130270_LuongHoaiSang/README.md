# Test Cases - Lương Hoài Sang (23130270)

**Thành viên:** Lương Hoài Sang  
**MSSV:** 23130270  
**Vai trò:** Nhóm trưởng  
**Website kiểm thử:** https://demo.mahocommerce.com/admin2941834/

## Chức năng được giao (MahoCommerce)

| STT | Chức năng | Phạm vi Test Case | File Test Case |
|-----|-----------|-------------------|----------------|
| 1 | Quản lý khối nội dung tĩnh (`CMS → Static Blocks`) | `SB_01` – `SB_20` (20 TC) + `DSB_01` – `DSB_11` (11 defect probes) | `Group05_23130270_LuongHoaiSang.xlsx` |
| 2 | Quản lý bình chọn (`CMS → Polls`) | `PL_01` – `PL_20` (20 TC) | `Group05_23130270_LuongHoaiSang.xlsx` |
| 3 | Quản lý Widget (`CMS → Widgets`) | `WG_01` – `WG_20` (20 TC) + `DWG_01` – `DWG_12` (12 defect probes) | `Group05_23130270_LuongHoaiSang.xlsx` |

*(Ngoài ra ở ASM9 có thêm 1 defect probe `DML_01` cho `CMS → Media Library`; các sheet `AddToCart`, `ManageCart`, `Discount` là phần ASM7 cũ trên website `thienlong.vn`.)*

## Automation Scripts & Reports

- **Công cụ:** Katalon Studio (Groovy + Selenium WebDriver)
- **Thư mục script gốc:** `../../test-script/Group5_23130270_LuongHoaiSang_Script/`
  - `23130270_LuongHoaiSang_ASM8.groovy` — 60 test cases (`SB_01..20`, `PL_01..20`, `WG_01..20`)
  - `23130270_LuongHoaiSang_ASM9.groovy` — 24 defect probes (`DSB_01..11`, `DWG_01..12`, `DML_01`)
  - `23130270_LuongHoaiSang_ASM7.groovy` — 13 test cases (ASM7 - `thienlong.vn`)
  - `report.html` — Báo cáo kết quả chạy test
- **Bản tích hợp chạy chung toàn nhóm:** `../../CauHinhTongHopChoScript/`
  - Test Cases: `TC_ASM8_StaticBlocks_Polls_Widgets`, `TC_ASM9_DefectProbes`
  - Test Suite riêng: `Test Suites/TS_23130270_LuongHoaiSang`
  - Test Suite toàn nhóm: `Test Suites/TS_Group05_All`
