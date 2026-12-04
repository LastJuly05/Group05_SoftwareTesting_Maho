import maho.MahoHelper
import org.openqa.selenium.*

/**
 * 23130035 - Doan Huy Cuong - ASM8
 * Module: Catalog > Products (TC_PRD_01 .. TC_PRD_28) = 28 TCs
 */
MahoHelper h = new MahoHelper('23130035_Cuong_Products')
def drv = { h.drv() }

String GRID_CSS = '#productGrid'

def newProduct = { Map ov = [:] ->
    String id = MahoHelper.uid()
    return ([
        name            : "Auto Product ${id}",
        sku             : "AUTO-SKU-${id}",
        description     : 'Mo ta san pham tu dong tao boi Katalon',
        shortDescription: 'Mo ta ngan',
        weight          : '1',
        price           : '99.99',
        qty             : '100'
    ] + ov)
}

def openProducts = {
    h.goToMenu('Catalog', 'Products')
    h.must(By.cssSelector(GRID_CSS), 'Product grid', 15)
}

def productRows = { -> drv().findElements(By.cssSelector("${GRID_CSS} table.data tbody tr[title]")) }

def cellTexts = { String colRegex ->
    int idx = h.gridColIndex("${GRID_CSS} table.data", colRegex)
    return productRows().collect { WebElement tr ->
        WebElement cell = tr.findElements(By.tagName('td'))[idx]
        String t = (cell.getText() ?: '').trim()
        if (!t) {
            try { t = (cell.findElement(By.cssSelector('[title]')).getAttribute('title') ?: '').trim() } catch (Throwable ignored) { }
        }
        return t
    }
}

def searchProducts = { Map opts ->
    if (opts.name != null) h.fillEl(h.must(By.cssSelector("${GRID_CSS} tr.filter input[name='name']"), 'Filter Name'), opts.name as String)
    if (opts.sku != null) h.fillEl(h.must(By.cssSelector("${GRID_CSS} tr.filter input[name='sku']"), 'Filter SKU'), opts.sku as String)
    if (opts.status != null) {
        String val = (opts.status as String).toLowerCase().contains('enab') ? '1' : '2'
        h.selectByValue(h.must(By.cssSelector("${GRID_CSS} tr.filter select[name='status']"), 'Filter Status'), val)
    }
    if (opts.type != null) {
        String val = (opts.type as String).toLowerCase().split(' ')[0]
        h.selectByValue(h.must(By.cssSelector("${GRID_CSS} tr.filter select[name='type']"), 'Filter Type'), val)
    }
    h.clickSearchBtn(GRID_CSS)
}

def startNewSimpleProduct = {
    h.clickBtn('^\\s*Add\\s*$', null, 8)
    h.waitIdle(6000)
    WebElement typeSel = h.findVisible(By.cssSelector('#product_type, select[name="type"]'), 4)
    if (typeSel != null) h.selectByValue(typeSel, 'simple')
    h.clickBtn('^\\s*Continue\\s*$', null, 8)
    h.waitIdle(6000)
}

def fillProduct = { Map d ->
    h.openTab('^\\s*General')
    if (d.name != null) h.fillEl(h.must(By.id('name'), 'Product Name'), d.name as String)
    if (d.description != null) {
        WebElement el = h.findVisible(By.id('description'), 1)
        if (el != null) h.fillEl(el, d.description as String)
    }
    if (d.shortDescription != null) {
        WebElement el = h.findVisible(By.id('short_description'), 1)
        if (el != null) h.fillEl(el, d.shortDescription as String)
    }
    if (d.sku != null) h.fillEl(h.must(By.id('sku'), 'Product SKU'), d.sku as String)
    if (d.weight != null) {
        WebElement el = h.findVisible(By.id('weight'), 1)
        if (el != null) h.fillEl(el, d.weight as String)
    }
    WebElement st = h.findVisible(By.id('status'), 1); if (st != null) h.selectByValue(st, '1')
    WebElement vis = h.findVisible(By.id('visibility'), 1); if (vis != null) h.selectByValue(vis, '4')

    if (d.price != null) {
        h.openTab('Prices')
        h.fillEl(h.must(By.id('price'), 'Product Price'), d.price as String)
        WebElement tc = h.findVisible(By.id('tax_class_id'), 1)
        if (tc != null) h.selectByValue(tc, '0')
    }
    if (d.qty != null) {
        h.openTab('Inventory')
        WebElement q = h.findVisible(By.id('inventory_qty'), 2)
        if (q != null) h.fillEl(q, d.qty as String)
    }
    WebElement webCb = h.findAttached(By.cssSelector('input[id^="product_website_"]'), 1)
    if (webCb != null) {
        h.openTab('Websites')
        webCb = h.mustAttached(By.cssSelector('input[id^="product_website_"]'), 'Website checkbox')
        h.setCheckbox(webCb, true)
    }
}

def saveProduct = {
    h.clickHeaderBtn('^\\s*Save\\s*$', 8)
    h.waitIdle(8000)
    h.pause(400)
}

def createSimpleProduct = { Map d ->
    startNewSimpleProduct()
    fillProduct(d)
    saveProduct()
}

def openFirstRow = {
    List<WebElement> rows = productRows()
    MahoHelper.check(!rows.isEmpty(), 'Khong co san pham nao trong grid')
    String url = rows[0].getAttribute('title')
    MahoHelper.check(url != null && url.length() > 0, 'Dong dau tien khong co URL edit')
    drv().navigate().to(url)
    h.waitIdle(6000)
}

def openProductBySku = { String sku ->
    searchProducts([sku: sku])
    openFirstRow()
}

def expectFieldError = { String adviceId, String regex ->
    WebElement adv = h.mustAttached(By.id(adviceId), "Validation advice #${adviceId}", 6)
    String txt = (adv.getAttribute('textContent') ?: adv.getText() ?: '').trim()
    MahoHelper.check(txt ==~ /(?is).*${regex}.*/, "Noi dung loi '${txt}' khong khop /${regex}/")
    MahoHelper.check(drv().getCurrentUrl().contains('catalog_product/new'), 'Form da roi khoi trang /new')
}

h.openAndLogin()
try {
    h.runTC('TC_PRD_01', 'Mo trang Manage Products hien thi grid san pham', {
        openProducts()
        MahoHelper.check(drv().getCurrentUrl().contains('catalog_product'), 'URL khong chua catalog_product')
    })

    h.runTC('TC_PRD_02', 'Grid hien thi day du cac cot chinh', {
        openProducts()
        List<String> hdrs = h.gridHeaders("${GRID_CSS} table.data")
        for (String col : ['ID', 'Name', 'Type', 'SKU', 'Price', 'Status']) {
            MahoHelper.check(hdrs.any { it.trim().equalsIgnoreCase(col) }, "Thieu cot ${col}")
        }
    })

    h.runTC('TC_PRD_03', 'Grid co it nhat 1 san pham va hien thi tong so ban ghi', {
        openProducts()
        MahoHelper.check(productRows().size() > 0, 'Grid khong co san pham nao')
        h.expectText('\\d+\\s+items?', 6)
    })

    h.runTC('TC_PRD_04', 'Nut Add Product hien thi', {
        openProducts()
        h.mustBtn('^\\s*Add\\s*$', null, 6)
    })

    h.runTC('TC_PRD_05', 'Tim kiem san pham theo Name', {
        openProducts()
        String name = cellTexts('^\\s*Name')[0]
        searchProducts([name: name])
        List<String> names = cellTexts('^\\s*Name')
        MahoHelper.check(!names.isEmpty() && names.every { it.toLowerCase().contains(name.toLowerCase()) }, 'Ket qua Name khong khop')
    })

    h.runTC('TC_PRD_06', 'Tim kiem san pham theo SKU', {
        openProducts()
        String sku = cellTexts('^\\s*SKU')[0]
        searchProducts([sku: sku])
        List<String> skus = cellTexts('^\\s*SKU')
        MahoHelper.check(!skus.isEmpty() && skus.every { it.toLowerCase().contains(sku.toLowerCase()) }, 'Ket qua SKU khong khop')
    })

    h.runTC('TC_PRD_07', 'Tim kiem tu khoa khong ton tai -> No records found', {
        openProducts()
        searchProducts([name: 'zzz_khong_ton_tai_987654'])
        WebElement empty = h.must(By.cssSelector("${GRID_CSS} td.empty-text"), 'Empty row', 8)
        MahoHelper.check(empty.getText().toLowerCase().contains('no records found'), 'Khong hien No records found')
    })

    h.runTC('TC_PRD_08', 'Tim kiem khong phan biet hoa thuong', {
        openProducts()
        String name = cellTexts('^\\s*Name')[0]
        searchProducts([name: name.toUpperCase()])
        MahoHelper.check(productRows().size() > 0, 'Khong ra ket qua khi tim chu hoa')
    })

    h.runTC('TC_PRD_09', 'Loc theo Status = Enabled', {
        openProducts()
        searchProducts([status: 'Enabled'])
        List<String> statuses = cellTexts('^\\s*Status')
        MahoHelper.check(!statuses.isEmpty() && statuses.every { it.toLowerCase().contains('enabled') }, 'Co dong khong phai Enabled')
    })

    h.runTC('TC_PRD_10', 'Loc theo Status = Disabled', {
        openProducts()
        searchProducts([status: 'Disabled'])
        List<String> statuses = cellTexts('^\\s*Status')
        MahoHelper.check(statuses.every { it.toLowerCase().contains('disabled') }, 'Co dong khong phai Disabled')
    })

    h.runTC('TC_PRD_11', 'Loc theo Type = Simple Product', {
        openProducts()
        searchProducts([type: 'Simple Product'])
        List<String> types = cellTexts('^\\s*Type')
        MahoHelper.check(!types.isEmpty() && types.every { it.toLowerCase().contains('simple') }, 'Co dong khong phai Simple')
    })

    h.runTC('TC_PRD_12', 'Reset Filter xoa dieu kien loc', {
        openProducts()
        searchProducts([name: 'zzz_khong_ton_tai_987654'])
        h.resetFilterIfPresent(GRID_CSS)
        String val = h.must(By.cssSelector("${GRID_CSS} tr.filter input[name='name']"), 'Filter Name').getAttribute('value') ?: ''
        MahoHelper.check(val == '' && productRows().size() > 0, 'Reset Filter khong khoi phuc grid')
    })

    h.runTC('TC_PRD_13', 'Sap xep theo Name khi click tieu de cot', {
        openProducts()
        int idx = h.gridColIndex("${GRID_CSS} table.data", '^\\s*Name\\s*$')
        WebElement link = drv().findElements(By.cssSelector("${GRID_CSS} thead tr.headings th"))[idx].findElement(By.tagName('a'))
        h.clickEl(link)
        h.waitIdle(6000)
        List<String> asc = cellTexts('^\\s*Name')
        MahoHelper.check(!asc.isEmpty(), 'Danh sach rong khi sort')
        link = drv().findElements(By.cssSelector("${GRID_CSS} thead tr.headings th"))[idx].findElement(By.tagName('a'))
        h.clickEl(link)
        h.waitIdle(6000)
        List<String> desc = cellTexts('^\\s*Name')
        MahoHelper.check(desc[0] != asc[0], 'Thu tu dong dau tien khong dao chieu')
    })

    h.runTC('TC_PRD_14', 'Doi so ban ghi moi trang (per page) sang 50', {
        openProducts()
        int before = productRows().size()
        WebElement lim = h.must(By.cssSelector("${GRID_CSS} select[name='limit']"), 'Limit select')
        h.selectByValue(lim, '50')
        h.waitIdle(6000)
        int after = productRows().size()
        MahoHelper.check(after >= before && after <= 50, "So dong sau doi limit: ${after} (truoc: ${before})")
    })

    h.runTC('TC_PRD_15', 'Click Add Product mo trang chon Attribute Set & Product Type', {
        openProducts()
        h.clickBtn('^\\s*Add\\s*$', null, 8)
        MahoHelper.check(drv().getCurrentUrl().contains('catalog_product/new'), 'URL khong chua catalog_product/new')
        h.mustBtn('^\\s*Continue\\s*$', null, 6)
    })

    h.runTC('TC_PRD_16', 'Chon Simple Product va Continue mo form tao san pham', {
        openProducts()
        startNewSimpleProduct()
        h.must(By.id('name'), 'Product Name', 8)
        h.must(By.id('sku'), 'Product SKU', 8)
    })

    h.runTC('TC_PRD_17', 'Tao Simple Product voi day du thong tin hop le', {
        openProducts()
        Map data = newProduct()
        createSimpleProduct(data)
        h.expectText('product has been saved', 12)
        openProducts()
        searchProducts([sku: data.sku])
        MahoHelper.check(productRows().size() == 1, 'Khong tim thay san pham vua tao')
    })

    h.runTC('TC_PRD_18', 'Tao san pham bo trong Name -> bao loi bat buoc', {
        openProducts()
        startNewSimpleProduct()
        fillProduct(newProduct([name: '']))
        saveProduct()
        expectFieldError('advice-required-entry-name', 'this is a required field')
    })

    h.runTC('TC_PRD_19', 'Tao san pham bo trong SKU -> bao loi bat buoc', {
        openProducts()
        startNewSimpleProduct()
        fillProduct(newProduct([sku: '']))
        saveProduct()
        expectFieldError('advice-required-entry-sku', 'this is a required field')
    })

    h.runTC('TC_PRD_20', 'Tao san pham bo trong Price -> bao loi bat buoc', {
        openProducts()
        startNewSimpleProduct()
        fillProduct(newProduct([price: '']))
        saveProduct()
        expectFieldError('advice-required-entry-price', 'this is a required field')
    })

    h.runTC('TC_PRD_21', 'Tao san pham voi Price am -> bao loi', {
        openProducts()
        startNewSimpleProduct()
        fillProduct(newProduct([price: '-10']))
        saveProduct()
        expectFieldError('advice-validate-zero-or-greater-price', '0 or greater')
    })

    h.runTC('TC_PRD_22', 'Tao san pham voi SKU da ton tai -> tu doi SKU hoac bao loi', {
        openProducts()
        Map data = newProduct()
        createSimpleProduct(data)
        h.expectSaved(12)
        openProducts()
        createSimpleProduct(newProduct([sku: data.sku]))
        MahoHelper.check(h.hasSavedMessage(5) || h.isBlocked('exist|already|error|sku'), 'Khong co thong bao saved hoac loi khi trung SKU')
    })

    h.runTC('TC_PRD_23', 'Mo trang chinh sua san pham from grid', {
        openProducts()
        openFirstRow()
        MahoHelper.check(drv().getCurrentUrl().contains('catalog_product/edit'), 'URL khong chua catalog_product/edit')
        MahoHelper.check((h.must(By.id('name'), 'Name').getAttribute('value') ?: '').length() > 0, 'Name rong')
    })

    h.runTC('TC_PRD_24', 'Sua ten san pham va luu thanh cong', {
        openProducts()
        Map data = newProduct()
        createSimpleProduct(data)
        openProducts()
        openProductBySku(data.sku)
        String newName = "${data.name} EDITED"
        h.fillEl(h.must(By.id('name'), 'Name'), newName)
        saveProduct()
        h.expectText('product has been saved', 12)
        openProducts()
        searchProducts([name: newName])
        MahoHelper.check(productRows().size() > 0, 'Khong tim thay san pham da sua')
    })

    h.runTC('TC_PRD_25', 'Doi Status sang Disabled va luu', {
        openProducts()
        Map data = newProduct()
        createSimpleProduct(data)
        openProducts()
        openProductBySku(data.sku)
        h.selectByLabel(h.must(By.id('status'), 'Status'), 'Disabled')
        saveProduct()
        h.expectText('product has been saved', 12)
        openProducts()
        searchProducts([sku: data.sku])
        MahoHelper.check(cellTexts('^\\s*Status')[0].toLowerCase().contains('disabled'), 'Status chua doi sang Disabled')
    })

    h.runTC('TC_PRD_26', 'Xoa san pham thanh cong', {
        openProducts()
        Map data = newProduct()
        createSimpleProduct(data)
        openProducts()
        openProductBySku(data.sku)
        h.confirmAction({ h.clickHeaderBtn('^\\s*Delete\\s*$', 8) }, true)
        h.expectText('product has been deleted|total of 1 record\\(s\\) have been deleted', 12)
        searchProducts([sku: data.sku])
        h.must(By.cssSelector("${GRID_CSS} td.empty-text"), 'Empty row sau khi xoa', 8)
    })

    h.runTC('TC_PRD_27', 'Mass action khong chon ban ghi nao -> thong bao chon item', {
        openProducts()
        WebElement sel = h.must(By.id('productGrid_massaction-select'), 'Mass action select', 6)
        new org.openqa.selenium.support.ui.Select(sel).selectByIndex(1)
        h.confirmAction({ h.clickBtn('^\\s*Submit\\s*$', '#productGrid_massaction', 6) }, true)
        MahoHelper.check((h.lastAlertText ?: h.bodyText()).toLowerCase().contains('please select items'), 'Khong thay thong bao Please select items')
    })

    h.runTC('TC_PRD_28', 'Nhan Back tu trang edit quay lai grid', {
        openProducts()
        openFirstRow()
        h.clickHeaderBtn('^\\s*Back\\s*$', 8)
        h.must(By.cssSelector(GRID_CSS), 'Product grid', 10)
        MahoHelper.check(drv().getCurrentUrl().contains('catalog_product'), 'Khong quay lai catalog_product')
    })
} finally {
    h.closeBrowserSafe()
    h.finishReport(true)
}

