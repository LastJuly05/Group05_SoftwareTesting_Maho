import maho.MahoHelper
import org.openqa.selenium.*
import org.openqa.selenium.support.ui.Select

/**
 * 23130072 - Nguyen Tan Dung - ASM8
 * Module 1: Customer Groups (CGR-1 .. CGR-29) = 29 TCs
 */
MahoHelper h = new MahoHelper('23130072_Dung_CustomerGroups')
def drv = { h.drv() }

String TS = String.valueOf(System.currentTimeMillis())[-6..-1]
String GCODE = '[name="code"]'
String G_SHARED = "Auto Group 01 ${TS}"
List<String> G_EXTRA = ['a' * 32, 'b' * 32, 'c' * 31, 'd' * 32, 'VIP-2026_A', 'Nhom Khach VIP', 'Nhóm Khách VIP', '<b>Auto</b>', 'A']

def gotoGroups = {
    h.goToRoute('customer_group')
    h.mustHeaderBtn('^\\s*Add', 10)
}
def gSearch = { String name ->
    gotoGroups()
    h.resetFilterIfPresent()
    h.filterGridByHeader('table.data', 'Group Name', name)
}
def cellExact = { String text ->
    drv().findElements(By.cssSelector('table.data tbody td')).findAll { WebElement td ->
        td.isDisplayed() && (td.getText() ?: '').trim() == text
    }
}
def rowOf = { String text ->
    drv().findElements(By.cssSelector('table.data tbody tr')).findAll { WebElement tr ->
        tr.isDisplayed() && tr.findElements(By.tagName('td')).any { (it.getText() ?: '').trim() == text }
    }
}
def openAddGroup = {
    gotoGroups()
    h.clickHeaderBtn('^\\s*Add', 8)
    h.must(By.cssSelector(GCODE), 'Group Name input', 8)
}
def createGroup = { String name ->
    openAddGroup()
    h.fillEl(h.must(By.cssSelector(GCODE), 'Group Name'), name)
    h.clickHeaderBtn('^\\s*Save(?! As)', 8)
    h.mustHeaderBtn('^\\s*Add', 10)
}
def openGroup = { String name ->
    gSearch(name)
    List<WebElement> cells = cellExact(name)
    MahoHelper.check(!cells.isEmpty(), "Khong tim thay group '${name}'")
    h.clickEl(cells[0])
    MahoHelper.check(h.must(By.cssSelector(GCODE), 'Group Name').getAttribute('value') == name, 'Group Name khong khop')
}
def expectGroup = { String name, boolean exists ->
    gSearch(name)
    int cnt = cellExact(name).size()
    MahoHelper.check(exists ? cnt >= 1 : cnt == 0, "Ky vong group '${name}' exists=${exists}, thuc te count=${cnt}")
}
def removeGroupsLike = { String term, boolean exact ->
    for (int k = 0; k < 40; k++) {
        gSearch(term)
        if (exact) {
            List<WebElement> cells = cellExact(term)
            if (cells.isEmpty()) return
            h.clickEl(cells[0])
        } else {
            List<WebElement> rows = h.gridDataRows('table.data')
            if (rows.isEmpty()) return
            h.clickEl(rows[0])
        }
        h.must(By.cssSelector(GCODE), 'Group Name', 8)
        h.confirmAction({ h.clickHeaderBtn('^\\s*Delete', 6) }, true)
        h.expectDeleted(10)
    }
}
def cleanGroups = { boolean withTs ->
    for (String n : G_EXTRA) {
        try { removeGroupsLike(n, true) } catch (Throwable ignored) { }
    }
    if (withTs) {
        try { removeGroupsLike(TS, false) } catch (Throwable ignored) { }
    }
}

h.openAndLogin()
try {
    cleanGroups(false)
    createGroup(G_SHARED)

    h.runTC('CGR-1', 'Kiem tra hien thi trang danh sach Customer Groups', {
        gotoGroups()
        h.resetFilterIfPresent()
        List<String> hdrs = h.gridHeaders('table.data').collect { it.toLowerCase() }
        for (String k : ['id', 'group name', 'tax class']) {
            MahoHelper.check(hdrs.any { it.startsWith(k) }, "Thieu cot ${k}")
        }
        for (String g : ['NOT LOGGED IN', 'General', 'Wholesale', 'Retailer']) {
            MahoHelper.check(!cellExact(g).isEmpty(), "Thieu nhom mac dinh ${g}")
        }
    })

    h.runTC('CGR-2', 'Kiem tra hien thi form Add New Customer Group', {
        openAddGroup()
        h.must(By.cssSelector('#tax_class_id, select[name="tax_class"]'), 'Tax Class select', 6)
        h.mustHeaderBtn('^\\s*Back', 6)
        h.mustHeaderBtn('^\\s*Reset\\s*$', 6)
        h.mustHeaderBtn('^\\s*Save', 6)
    })

    h.runTC('CGR-3', 'Them nhom khach hang voi du lieu hop le', {
        String name = "Auto Group 03 ${TS}"
        openAddGroup()
        h.fillEl(h.must(By.cssSelector(GCODE), 'Group Name'), name)
        Select taxSel = new Select(h.must(By.cssSelector('#tax_class_id, select[name="tax_class"]'), 'Tax Class'))
        MahoHelper.check(taxSel.getFirstSelectedOption().getText().contains('Retail Customer'), 'Tax class mac dinh khong phai Retail Customer')
        h.clickHeaderBtn('^\\s*Save(?! As)', 8)
        h.expectText('The customer group has been saved\\.', 10)
        gSearch(name)
        MahoHelper.check(rowOf(name)[0].getText().contains('Retail Customer'), 'Dong moi khong chua Retail Customer')
    })

    h.runTC('CGR-4', 'Them nhom co ky tu dac biet cho phep trong ten', {
        removeGroupsLike('VIP-2026_A', true)
        createGroup('VIP-2026_A')
        expectGroup('VIP-2026_A', true)
    })

    h.runTC('CGR-5', 'Them nhom khi de trong Group Name', {
        openAddGroup()
        h.fillEl(h.must(By.cssSelector(GCODE), 'Group Name'), '')
        h.clickHeaderBtn('^\\s*Save(?! As)', 6)
        h.expectText('This is a required field\\.', 8)
        MahoHelper.check(!h.hasSavedMessage(1), 'Khong duoc bao saved')
    })

    h.runTC('CGR-6', 'Them nhom khi Group Name chi chua khoang trang', {
        openAddGroup()
        h.fillEl(h.must(By.cssSelector(GCODE), 'Group Name'), '     ')
        h.clickHeaderBtn('^\\s*Save(?! As)', 6)
        h.expectText('This is a required field\\.', 8)
        MahoHelper.check(!h.hasSavedMessage(1), 'Khong duoc bao saved')
    })

    h.runTC('CGR-7', 'Them nhom voi Group Name dung 32 ky tu (gia tri bien)', {
        String n = 'a' * 32
        removeGroupsLike(n, true)
        openAddGroup()
        h.fillEl(h.must(By.cssSelector(GCODE), 'Group Name'), n)
        h.clickHeaderBtn('^\\s*Save(?! As)', 8)
        h.expectText('The customer group has been saved\\.', 10)
        expectGroup(n, true)
    })

    h.runTC('CGR-8', 'Them nhom voi Group Name 33 ky tu (vuot gia tri bien)', {
        openAddGroup()
        WebElement inp = h.must(By.cssSelector(GCODE), 'Group Name')
        h.fillEl(inp, 'b' * 33)
        int len = (inp.getAttribute('value') ?: '').length()
        h.clickHeaderBtn('^\\s*Save(?! As)', 6)
        if (len > 32) {
            MahoHelper.check(h.isBlocked('validation|length|characters|32'), 'Khong bao loi validation khi > 32 ky tu')
        } else {
            MahoHelper.check(len <= 32, 'Input khong tu gioi han 32 ky tu')
        }
        h.noFatalError()
        expectGroup('b' * 33, false)
    })

    h.runTC('CGR-9', 'Them nhom trung ten voi nhom da co', {
        openAddGroup()
        h.fillEl(h.must(By.cssSelector(GCODE), 'Group Name'), G_SHARED)
        h.clickHeaderBtn('^\\s*Save(?! As)', 6)
        h.expectText('already exists', 10)
        expectGroup(G_SHARED, true)
    })

    h.runTC('CGR-10', 'Bam nut Back khi dang them nhom', {
        String n = "Auto Group Back ${TS}"
        openAddGroup()
        h.fillEl(h.must(By.cssSelector(GCODE), 'Group Name'), n)
        h.clickHeaderBtn('^\\s*Back', 6)
        h.mustHeaderBtn('^\\s*Add', 8)
        expectGroup(n, false)
    })

    h.runTC('CGR-11', 'Mo form sua nhom tu danh sach', {
        openGroup(G_SHARED)
        Select taxSel = new Select(h.must(By.cssSelector('#tax_class_id, select[name="tax_class"]'), 'Tax Class'))
        MahoHelper.check(taxSel.getFirstSelectedOption().getText().contains('Retail Customer'), 'Tax class khong khop')
        h.mustHeaderBtn('^\\s*Delete', 6)
    })

    h.runTC('CGR-12', 'Sua Group Name va luu', {
        String n = "Auto Group 12 ${TS}", e = "Auto Group 12 Edited ${TS}"
        createGroup(n)
        openGroup(n)
        h.fillEl(h.must(By.cssSelector(GCODE), 'Group Name'), e)
        h.clickHeaderBtn('^\\s*Save(?! As)', 8)
        h.expectText('The customer group has been saved\\.', 10)
        expectGroup(e, true)
        expectGroup(n, false)
    })

    h.runTC('CGR-13', 'Sua nhom nhung xoa trong Group Name', {
        openGroup(G_SHARED)
        h.fillEl(h.must(By.cssSelector(GCODE), 'Group Name'), '')
        h.clickHeaderBtn('^\\s*Save(?! As)', 6)
        h.expectText('This is a required field\\.', 8)
        MahoHelper.check(!h.hasSavedMessage(1), 'Khong duoc saved')
        expectGroup(G_SHARED, true)
    })

    h.runTC('CGR-14', 'Sua ten nhom thanh ten da ton tai', {
        openGroup(G_SHARED)
        h.fillEl(h.must(By.cssSelector(GCODE), 'Group Name'), 'General')
        h.clickHeaderBtn('^\\s*Save(?! As)', 6)
        h.expectText('already exists', 10)
        expectGroup(G_SHARED, true)
    })

    h.runTC('CGR-15', 'Nhom mac dinh NOT LOGGED IN khong duoc xoa', {
        gotoGroups()
        h.resetFilterIfPresent()
        h.clickEl(cellExact('NOT LOGGED IN')[0])
        h.must(By.cssSelector(GCODE), 'Group Name', 8)
        MahoHelper.check(h.findHeaderBtn('^\\s*Delete', 2) == null, 'NOT LOGGED IN van hien nut Delete')
    })

    h.runTC('CGR-16', 'Xoa nhom - chon Huy o hop xac nhan', {
        openGroup(G_SHARED)
        boolean seen = h.confirmAction({ h.clickHeaderBtn('^\\s*Delete', 6) }, false)
        MahoHelper.check(seen, 'Khong thay hop xac nhan xoa')
        h.must(By.cssSelector(GCODE), 'Group Name', 6)
        expectGroup(G_SHARED, true)
    })

    h.runTC('CGR-17', 'Xoa nhom - xac nhan xoa', {
        String n = "Auto Group 17 ${TS}"
        createGroup(n)
        openGroup(n)
        boolean seen = h.confirmAction({ h.clickHeaderBtn('^\\s*Delete', 6) }, true)
        MahoHelper.check(seen, 'Khong thay hop xac nhan xoa')
        h.expectText('The customer group has been deleted\\.', 10)
        expectGroup(n, false)
    })

    h.runTC('CGR-18', 'Loc danh sach theo ten nhom co ket qua', {
        gSearch('Auto Group')
        List<WebElement> rows = h.gridDataRows('table.data')
        MahoHelper.check(!rows.isEmpty() && rows.every { it.getText().toLowerCase().contains('auto group') }, 'Ket qua loc Auto Group khong khop')
    })

    h.runTC('CGR-19', 'Loc danh sach voi tu khoa khong ton tai', {
        gSearch('xyzabc123')
        h.expectText('No records found\\.', 8)
    })

    h.runTC('CGR-20', 'Them nhom voi ten tieng Viet co dau', {
        String vn = 'Nhóm Khách VIP'
        removeGroupsLike(vn, true)
        createGroup(vn)
        expectGroup(vn, true)
    })

    h.runTC('CGR-21', 'Them nhom voi ten chua the HTML', {
        removeGroupsLike('<b>Auto</b>', true)
        openAddGroup()
        h.fillEl(h.must(By.cssSelector(GCODE), 'Group Name'), '<b>Auto</b>')
        h.clickHeaderBtn('^\\s*Save(?! As)', 8)
        h.noFatalError()
        gSearch('<b>Auto</b>')
        MahoHelper.check(drv().findElements(By.cssSelector('table.data tbody b')).isEmpty(), 'HTML bi render thanh the <b>')
    })

    h.runTC('CGR-22', 'Them nhom voi ten 1 ky tu (gia tri bien duoi)', {
        removeGroupsLike('A', true)
        createGroup('A')
        expectGroup('A', true)
    })

    h.runTC('CGR-23', 'Them nhom voi ten 31 ky tu (sat gia tri bien tren)', {
        String n = 'c' * 31
        removeGroupsLike(n, true)
        openAddGroup()
        h.fillEl(h.must(By.cssSelector(GCODE), 'Group Name'), n)
        h.clickHeaderBtn('^\\s*Save(?! As)', 8)
        h.expectText('The customer group has been saved\\.', 10)
        expectGroup(n, true)
    })

    h.runTC('CGR-24', 'Them nhom trung ten nhung khac chu hoa/thuong', {
        openAddGroup()
        h.fillEl(h.must(By.cssSelector(GCODE), 'Group Name'), G_SHARED.toUpperCase())
        h.clickHeaderBtn('^\\s*Save(?! As)', 8)
        h.expectText('The customer group has been saved\\.', 10)
    })

    h.runTC('CGR-25', 'Nut Reset tren form them nhom', {
        openAddGroup()
        h.fillEl(h.must(By.cssSelector(GCODE), 'Group Name'), 'Auto Group Reset')
        h.clickHeaderBtn('^\\s*Reset\\s*$', 6)
        h.waitIdle(4000)
        MahoHelper.check((h.must(By.cssSelector(GCODE), 'Group Name').getAttribute('value') ?: '') == '', 'Reset khong xoa Group Name')
    })

    h.runTC('CGR-26', 'Sua nhom roi bam Back (khong luu)', {
        openGroup(G_SHARED)
        String tmp = "Auto Group Khong Luu ${TS}"
        h.fillEl(h.must(By.cssSelector(GCODE), 'Group Name'), tmp)
        h.clickHeaderBtn('^\\s*Back', 6)
        h.mustHeaderBtn('^\\s*Add', 8)
        expectGroup(G_SHARED, true)
        expectGroup(tmp, false)
    })

    h.runTC('CGR-27', 'Sua ten nhom thanh 33 ky tu', {
        String n = "Auto Group 27 ${TS}"
        createGroup(n)
        openGroup(n)
        WebElement inp = h.must(By.cssSelector(GCODE), 'Group Name')
        h.fillEl(inp, 'd' * 33)
        int len = (inp.getAttribute('value') ?: '').length()
        h.clickHeaderBtn('^\\s*Save(?! As)', 6)
        if (len > 32) {
            MahoHelper.check(h.isBlocked('validation|length|characters|32'), 'Khong bao loi validation khi > 32 ky tu')
        } else {
            MahoHelper.check(len <= 32, 'Input khong gioi han 32 ky tu')
        }
        h.noFatalError()
        expectGroup('d' * 33, false)
    })

    h.runTC('CGR-28', 'Nhom vua them xuat hien trong form Add New Customer', {
        h.goToRoute('customer')
        h.clickHeaderBtn('^\\s*Add', 8)
        WebElement grpSel = h.must(By.cssSelector('select[name="account[group_id]"]'), 'Customer group select', 8)
        boolean found = new Select(grpSel).getOptions().any { it.getText().trim() == G_SHARED }
        MahoHelper.check(found, "Khong thay nhom '${G_SHARED}' trong form Add Customer")
    })

    h.runTC('CGR-29', 'Loc danh sach khong phan biet chu hoa/thuong', {
        gSearch('auto group')
        MahoHelper.check(!cellExact(G_SHARED).isEmpty(), "Khong tim thay '${G_SHARED}' khi loc chu thuong")
    })
} finally {
    try { cleanGroups(true) } catch (Throwable ignored) { }
    h.closeBrowserSafe()
    h.finishReport(true)
}

