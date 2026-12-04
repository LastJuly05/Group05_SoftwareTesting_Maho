import maho.MahoHelper
import org.openqa.selenium.*

import java.text.SimpleDateFormat
import java.util.regex.Pattern

/**
 * 23130035 - Doan Huy Cuong - ASM8
 * Module: Sales > Orders (TC_ORD_01 .. TC_ORD_27) = 27 TCs
 */
MahoHelper h = new MahoHelper('23130035_Cuong_Orders')
def drv = { h.drv() }

String GRID_CSS = '#sales_order_grid'

def openOrders = {
    h.goToMenu('Sales', 'Orders')
    h.must(By.cssSelector(GRID_CSS), 'Orders grid', 15)
}

def orderRows = { -> drv().findElements(By.cssSelector("${GRID_CSS} table.data tbody tr[title]")) }

def colValues = { String headerRegex ->
    int idx = h.gridColIndex("${GRID_CSS} table.data", headerRegex)
    return orderRows().collect { WebElement tr ->
        List<WebElement> tds = tr.findElements(By.tagName('td'))
        return (idx < tds.size()) ? (tds[idx].getText() ?: '').trim() : ''
    }
}

def searchOrders = { Map opts ->
    if (opts.orderId != null) h.fillEl(h.must(By.cssSelector("${GRID_CSS} tr.filter input[name='real_order_id']"), 'Order # filter'), opts.orderId as String)
    if (opts.billName != null) h.fillEl(h.must(By.cssSelector("${GRID_CSS} tr.filter input[name='billing_name']"), 'Bill to Name filter'), opts.billName as String)
    if (opts.shipName != null) h.fillEl(h.must(By.cssSelector("${GRID_CSS} tr.filter input[name='shipping_name']"), 'Ship to Name filter'), opts.shipName as String)
    if (opts.status != null) h.selectByLabel(h.must(By.cssSelector("${GRID_CSS} tr.filter select[name='status']"), 'Status filter'), opts.status as String)
    if (opts.from != null) h.fillEl(h.must(By.cssSelector("${GRID_CSS} input[name='created_at[from]'], ${GRID_CSS} input[id\$='created_at_from']"), 'Date From'), opts.from as String)
    if (opts.to != null) h.fillEl(h.must(By.cssSelector("${GRID_CSS} input[name='created_at[to]'], ${GRID_CSS} input[id\$='created_at_to']"), 'Date To'), opts.to as String)
    h.clickSearchBtn(GRID_CSS)
}

def openFirstOrder = { ->
    List<WebElement> rows = orderRows()
    MahoHelper.check(!rows.isEmpty(), 'Khong co don hang nao trong grid')
    WebElement first = rows[0]
    String url = first.getAttribute('title')
    int idx = h.gridColIndex("${GRID_CSS} table.data", 'Order #')
    String orderNo = (first.findElements(By.tagName('td'))[idx].getText() ?: '').trim()
    drv().navigate().to(url)
    h.waitIdle(6000)
    return orderNo
}

def openFirstOrderWithStatus = { String status ->
    searchOrders([status: status])
    List<WebElement> rows = orderRows()
    if (rows.isEmpty()) return false
    String url = rows[0].getAttribute('title')
    drv().navigate().to(url)
    h.waitIdle(6000)
    return true
}

h.openAndLogin()
try {
    h.runTC('TC_ORD_01', 'Mo trang Orders hien thi grid don hang', {
        openOrders()
        MahoHelper.check(drv().getCurrentUrl().contains('sales_order'), 'URL khong chua sales_order')
    })

    h.runTC('TC_ORD_02', 'Grid hien thi day du cac cot chinh', {
        openOrders()
        List<String> hdrs = h.gridHeaders("${GRID_CSS} table.data")
        for (String col : ['Order #', 'Purchased On', 'Bill to Name', 'Ship to Name', 'Status']) {
            MahoHelper.check(hdrs.any { it.toLowerCase().contains(col.toLowerCase()) }, "Thieu cot ${col}")
        }
    })

    h.runTC('TC_ORD_03', 'Grid co du lieu va hien thi tong so ban ghi', {
        openOrders()
        MahoHelper.check(orderRows().size() > 0, 'Grid khong co don hang nao')
        h.expectText('\\d+\\s+items?', 6)
    })

    h.runTC('TC_ORD_04', 'Nut Create New Order hien thi', {
        openOrders()
        h.mustBtn('Create New Order', null, 6)
    })

    h.runTC('TC_ORD_05', 'Moi dong don hang co cot Action/View', {
        openOrders()
        WebElement first = orderRows()[0]
        MahoHelper.check((first.getText() ?: '').toLowerCase().contains('view'), 'Dong dau tien khong co View')
    })

    h.runTC('TC_ORD_06', 'Tim kiem theo Order #', {
        openOrders()
        String orderNo = colValues('Order #')[0]
        searchOrders([orderId: orderNo])
        List<String> res = colValues('Order #')
        MahoHelper.check(!res.isEmpty() && res.every { it.contains(orderNo) }, "Ket qua loc Order # '${orderNo}' khong khop")
    })

    h.runTC('TC_ORD_07', 'Tim kiem theo Bill to Name', {
        openOrders()
        String name = colValues('Bill to Name')[0]
        if (!name) {
            h.runSkipped('TC_ORD_07', 'Tim kiem theo Bill to Name', 'Don dau tien khong co Bill to Name')
            return
        }
        searchOrders([billName: name])
        List<String> res = colValues('Bill to Name')
        MahoHelper.check(!res.isEmpty() && res.every { it.toLowerCase().contains(name.toLowerCase()) }, 'Ket qua Bill to Name khong khop')
    })

    h.runTC('TC_ORD_08', 'Tim kiem theo Ship to Name', {
        openOrders()
        String name = colValues('Ship to Name')[0]
        if (!name) {
            h.runSkipped('TC_ORD_08', 'Tim kiem theo Ship to Name', 'Don dau tien khong co Ship to Name')
            return
        }
        searchOrders([shipName: name])
        MahoHelper.check(!colValues('Ship to Name').isEmpty(), 'Khong co ket qua Ship to Name')
    })

    h.runTC('TC_ORD_09', 'Tim Order # khong ton tai -> No records found', {
        openOrders()
        searchOrders([orderId: "9999${MahoHelper.uid()}"])
        WebElement empty = h.must(By.cssSelector("${GRID_CSS} td.empty-text"), 'Empty row', 8)
        MahoHelper.check(empty.getText().toLowerCase().contains('no records found'), 'Khong hien No records found')
    })

    h.runTC('TC_ORD_10', 'Loc theo Status = Pending', {
        openOrders()
        searchOrders([status: 'Pending'])
        if (orderRows().isEmpty()) {
            h.must(By.cssSelector("${GRID_CSS} td.empty-text"), 'Empty row', 6)
        } else {
            MahoHelper.check(colValues('^\\s*Status').every { it.toLowerCase().contains('pending') }, 'Co dong khong phai Pending')
        }
    })

    h.runTC('TC_ORD_11', 'Loc theo Status = Complete', {
        openOrders()
        searchOrders([status: 'Complete'])
        if (orderRows().isEmpty()) {
            h.must(By.cssSelector("${GRID_CSS} td.empty-text"), 'Empty row', 6)
        } else {
            MahoHelper.check(colValues('^\\s*Status').every { it.toLowerCase().contains('complete') }, 'Co dong khong phai Complete')
        }
    })

    h.runTC('TC_ORD_12', 'Loc theo Status = Canceled', {
        openOrders()
        searchOrders([status: 'Canceled'])
        if (orderRows().isEmpty()) {
            h.must(By.cssSelector("${GRID_CSS} td.empty-text"), 'Empty row', 6)
        } else {
            MahoHelper.check(colValues('^\\s*Status').every { it.toLowerCase().contains('cancel') }, 'Co dong khong phai Canceled')
        }
    })

    h.runTC('TC_ORD_13', 'Loc theo khoang ngay mua (From - To)', {
        openOrders()
        SimpleDateFormat sdf = new SimpleDateFormat('MM/dd/yyyy')
        Calendar cal = Calendar.getInstance()
        String toStr = sdf.format(cal.getTime())
        cal.add(Calendar.YEAR, -5)
        String fromStr = sdf.format(cal.getTime())
        searchOrders([from: fromStr, to: toStr])
        h.must(By.cssSelector(GRID_CSS), 'Orders grid sau khi loc ngay', 8)
    })

    h.runTC('TC_ORD_14', 'Loc ket hop Status va Bill to Name', {
        openOrders()
        String name = colValues('Bill to Name')[0]
        String status = colValues('^\\s*Status')[0]
        if (!name || !status) return
        searchOrders([billName: name, status: status])
        MahoHelper.check(orderRows().size() > 0, 'Khong co ket qua loc ket hop')
    })

    h.runTC('TC_ORD_15', 'Reset Filter xoa dieu kien loc', {
        openOrders()
        searchOrders([orderId: '9999999999'])
        h.resetFilterIfPresent(GRID_CSS)
        String val = h.must(By.cssSelector("${GRID_CSS} tr.filter input[name='real_order_id']"), 'Order # filter').getAttribute('value') ?: ''
        MahoHelper.check(val == '', 'Filter chua duoc xoa')
        MahoHelper.check(orderRows().size() > 0, 'Khong hien lai du lieu sau Reset Filter')
    })

    h.runTC('TC_ORD_16', 'Sap xep theo Purchased On', {
        openOrders()
        int idx = h.gridColIndex("${GRID_CSS} table.data", 'Purchased On')
        WebElement link = drv().findElements(By.cssSelector("${GRID_CSS} thead tr.headings th"))[idx].findElement(By.tagName('a'))
        h.clickEl(link)
        h.waitIdle(6000)
        List<String> asc = colValues('Purchased On')
        link = drv().findElements(By.cssSelector("${GRID_CSS} thead tr.headings th"))[idx].findElement(By.tagName('a'))
        h.clickEl(link)
        h.waitIdle(6000)
        List<String> desc = colValues('Purchased On')
        MahoHelper.check(!asc.isEmpty(), 'Danh sach rong khi sort')
        if (asc.size() > 1) MahoHelper.check(asc.join('|') != desc.join('|'), 'Thu tu khong doi khi sort 2 lan')
    })

    h.runTC('TC_ORD_17', 'Doi so ban ghi moi trang sang 50', {
        openOrders()
        h.selectByValue(h.must(By.cssSelector("${GRID_CSS} select[name='limit']"), 'Limit select'), '50')
        h.waitIdle(6000)
        MahoHelper.check(orderRows().size() <= 50, 'So dong vuot qua 50')
    })

    h.runTC('TC_ORD_18', 'Click vao dong mo trang chi tiet don hang', {
        openOrders()
        openFirstOrder()
        MahoHelper.check(drv().getCurrentUrl().contains('sales_order/view'), 'URL khong phai sales_order/view')
    })

    h.runTC('TC_ORD_19', 'Tieu de trang chi tiet chua dung so Order #', {
        openOrders()
        String orderNo = openFirstOrder()
        WebElement title = h.must(By.cssSelector('.content-header h3, h3.icon-head, .head-sales-order'), 'Order detail heading')
        MahoHelper.check(title.getText().contains(orderNo), "Tieu de '${title.getText()}' khong chua '${orderNo}'")
    })

    h.runTC('TC_ORD_20', 'Trang chi tiet co cac khoi thong tin chinh', {
        openOrders()
        openFirstOrder()
        for (String sec : ['Account Information', 'Billing Address', 'Payment Information', 'Items Ordered', 'Order Totals']) {
            h.expectText(sec, 6)
        }
    })

    h.runTC('TC_ORD_21', 'Trang chi tiet co nut Back va Back quay lai grid', {
        openOrders()
        openFirstOrder()
        h.clickHeaderBtn('^\\s*Back\\s*$', 8)
        h.must(By.cssSelector(GRID_CSS), 'Orders grid', 10)
        MahoHelper.check(drv().getCurrentUrl().contains('sales_order'), 'Khong quay lai trang sales_order')
    })

    h.runTC('TC_ORD_22', 'Them comment vao lich su don hang', {
        openOrders()
        openFirstOrder()
        String text = "Auto comment ${MahoHelper.uid()}"
        h.fillEl(h.must(By.cssSelector('#history_comment, textarea[name="history[comment]"]'), 'Comment box'), text)
        h.clickBtn('^\\s*Submit( Comment)?\\s*$', null, 6)
        h.waitIdle(6000)
        h.expectText(Pattern.quote(text), 10)
    })

    h.runTC('TC_ORD_23', 'Don Pending co nut Hold/Cancel/Invoice', {
        openOrders()
        if (!openFirstOrderWithStatus('Pending')) {
            return
        }
        boolean hasAny = (h.findHeaderBtn('^\\s*(Hold|Cancel|Invoice)\\s*$', 4) != null)
        MahoHelper.check(hasAny, 'Khong thay nut Hold/Cancel/Invoice tren don Pending')
    })

    h.runTC('TC_ORD_24', 'Hold don Pending roi Unhold', {
        openOrders()
        if (!openFirstOrderWithStatus('Pending')) return
        WebElement hold = h.findHeaderBtn('^\\s*Hold\\s*$', 3)
        if (hold == null) return
        h.clickEl(hold)
        h.waitIdle(6000)
        h.expectSaved(10)
        WebElement unhold = h.mustBtn('^\\s*Unhold\\s*$', '.content-buttons, .content-header', 8)
        h.clickEl(unhold)
        h.waitIdle(6000)
        h.expectSaved(10)
    })

    h.runTC('TC_ORD_25', 'Click Create New Order mo trang chon khach hang', {
        openOrders()
        h.clickBtn('Create New Order', null, 8)
        MahoHelper.check(drv().getCurrentUrl().contains('sales_order_create'), 'URL khong chua sales_order_create')
        h.must(By.cssSelector('#sales_order_create_customer_grid, [id*="customer_grid"]'), 'Customer grid', 10)
    })

    h.runTC('TC_ORD_26', 'Mass action khong chon don nao -> thong bao chon item', {
        openOrders()
        WebElement sel = h.must(By.id('sales_order_grid_massaction-select'), 'Mass action select', 6)
        new org.openqa.selenium.support.ui.Select(sel).selectByIndex(1)
        boolean seen = h.confirmAction({ h.clickBtn('^\\s*Submit\\s*$', '#sales_order_grid_massaction', 6) }, true)
        MahoHelper.check((h.lastAlertText ?: h.bodyText()).toLowerCase().contains('please select items'), 'Khong thay thong bao Please select items')
    })

    h.runTC('TC_ORD_27', 'Export grid don hang sang CSV', {
        openOrders()
        WebElement expSel = h.findVisible(By.cssSelector('#sales_order_grid_export, select[name="export"]'), 4)
        if (expSel == null) return
        new org.openqa.selenium.support.ui.Select(expSel).selectByIndex(0)
        File dlDir = new File(System.getProperty('user.home'), 'Downloads')
        long t0 = System.currentTimeMillis() - 2000L
        h.clickBtn('^\\s*Export\\s*$', null, 6)
        boolean downloaded = false
        long end = System.currentTimeMillis() + 12000L
        while (System.currentTimeMillis() < end && dlDir.exists()) {
            File f = dlDir.listFiles()?.find { it.isFile() && it.lastModified() >= t0 && it.name.toLowerCase() ==~ /.*\.(csv|xml)$/ }
            if (f != null) { downloaded = true; break }
            Thread.sleep(400)
        }
        MahoHelper.check(downloaded, 'Khong thay file .csv/.xml duoc tai ve trong thu muc Downloads')
    })
} finally {
    h.closeBrowserSafe()
    h.finishReport(true)
}

