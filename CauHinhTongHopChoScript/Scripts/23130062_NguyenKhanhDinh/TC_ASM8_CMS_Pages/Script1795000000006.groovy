import maho.MahoHelper
import org.openqa.selenium.*
import org.openqa.selenium.support.ui.Select

/**
 * 23130062 - Nguyen Khanh Dinh - ASM8 (CN1)
 * Module: CMS > Pages (TC01 .. TC28) = 28 TCs
 */
MahoHelper h = new MahoHelper('23130062_Dinh_CMS_Pages')
def drv = { h.drv() }

def openPages = {
    h.goToMenu('CMS', 'Pages')
    h.expectText('Manage Pages', 12)
}

def openAddPage = {
    h.clickHeaderBtn('^\\s*Add\\s*$', 8)
    h.expectText('New Page', 10)
}

def openTab = { String name ->
    WebElement link = h.must(By.xpath("//*[@id='page_tabs']//a[normalize-space(.)='${name}']"), "Tab ${name}", 8)
    h.clickEl(link)
}

def fillContent = { String text = 'Noi dung test tu dong' ->
    openTab('Content')
    h.must(By.cssSelector('input[name="content_heading"]'), 'Content Heading', 8)
    List<WebElement> iframes = drv().findElements(By.cssSelector('iframe[id$="_ifr"]'))
    if (!iframes.isEmpty() && iframes[0].isDisplayed()) {
        drv().switchTo().frame(iframes[0])
        try {
            WebElement body = h.must(By.tagName('body'), 'Editor body', 5)
            body.click()
            body.clear()
            body.sendKeys(text)
        } finally {
            drv().switchTo().defaultContent()
        }
        return
    }
    WebElement editable = h.findVisible(By.cssSelector('[contenteditable="true"]'), 1)
    if (editable != null) {
        editable.click()
        h.js("arguments[0].innerText = arguments[1];", editable, text)
        return
    }
    WebElement ta = h.mustAttached(By.cssSelector('textarea[name="content"]'), 'Content textarea', 5)
    h.js("arguments[0].value = arguments[1]; arguments[0].dispatchEvent(new Event('input',{bubbles:true})); arguments[0].dispatchEvent(new Event('change',{bubbles:true}));", ta, text)
}

def titleInput = { -> h.must(By.cssSelector('input[name="title"]'), 'Page Title') }
def urlKeyInput = { -> h.must(By.cssSelector('input[name="identifier"]'), 'URL Key') }
def gridTitleFilter = { -> h.must(By.cssSelector('#cmsPageGrid input[name="title"]'), 'Grid Title filter') }
def gridUrlKeyFilter = { -> h.must(By.cssSelector('#cmsPageGrid input[name="identifier"]'), 'Grid URL Key filter') }
def gridRows = { -> drv().findElements(By.cssSelector('#cmsPageGrid_table tbody tr')) }

h.openAndLogin()
try {
    h.runTC('TC01', 'Hien thi dung tieu de va nut Add', {
        openPages()
        h.expectText('Manage Pages', 8)
        h.mustHeaderBtn('^\\s*Add\\s*$', 6)
    })

    h.runTC('TC02', 'Grid hien thi du cac cot', {
        openPages()
        String thead = (h.must(By.cssSelector('#cmsPageGrid_table thead'), 'Table thead').getText() ?: '')
        for (String col : ['Title', 'URL Key', 'Layout', 'Store View', 'Status', 'Date Created', 'Last Modified', 'Action']) {
            MahoHelper.check(thead.contains(col), "Thieu cot ${col}")
        }
    })

    h.runTC('TC03', 'Grid co du lieu va hien thi tong so items', {
        openPages()
        String pager = h.must(By.cssSelector('#cmsPageGrid td.pager'), 'Pager').getText()
        MahoHelper.check((pager =~ /\d+\s+items/).find(), "Pager khong co so items: ${pager}")
        MahoHelper.check(gridRows().size() > 0, 'Grid khong co dong du lieu')
    })

    h.runTC('TC04', 'Mac dinh 20 dong moi trang', {
        openPages()
        String lim = h.must(By.cssSelector('#cmsPageGrid select[name="limit"]'), 'Limit').getAttribute('value')
        MahoHelper.check(lim == '20', "Limit mac dinh la ${lim}, ky vong 20")
        MahoHelper.check(gridRows().size() <= 20, 'So dong vuot qua 20')
    })

    h.runTC('TC05', 'Doi so dong moi trang sang 50', {
        openPages()
        WebElement lim = h.must(By.cssSelector('#cmsPageGrid select[name="limit"]'), 'Limit')
        h.selectByValue(lim, '50')
        h.waitIdle(6000)
        MahoHelper.check(h.must(By.cssSelector('#cmsPageGrid select[name="limit"]'), 'Limit').getAttribute('value') == '50', 'Limit khong doi sang 50')
        MahoHelper.check(gridRows().size() <= 50, 'So dong vuot qua 50')
    })

    h.runTC('TC06', 'Phan trang: sang trang 2', {
        openPages()
        WebElement pInput = h.must(By.cssSelector('#cmsPageGrid input[name="page"]'), 'Page input')
        h.fillEl(pInput, '2')
        pInput.sendKeys(Keys.ENTER)
        h.waitIdle(6000)
        MahoHelper.check(h.must(By.cssSelector('#cmsPageGrid input[name="page"]'), 'Page input').getAttribute('value') == '2', 'Khong chuyen sang trang 2')
    })

    h.runTC('TC07', 'Loc theo Title', {
        openPages()
        h.fillEl(gridTitleFilter(), '404')
        h.clickSearchBtn('#cmsPageGrid')
        MahoHelper.check(gridRows()[0].getText().contains('404'), 'Dong dau tien khong chua 404')
    })

    h.runTC('TC08', 'Loc theo URL Key', {
        openPages()
        h.fillEl(gridUrlKeyFilter(), 'no-route')
        h.clickSearchBtn('#cmsPageGrid')
        MahoHelper.check(gridRows()[0].getText().contains('no-route'), 'Dong dau tien khong chua no-route')
    })

    h.runTC('TC09', 'Loc khong co ket qua', {
        openPages()
        h.fillEl(gridTitleFilter(), 'zzz_khong_ton_tai_123')
        h.clickSearchBtn('#cmsPageGrid')
        WebElement empty = h.must(By.cssSelector('#cmsPageGrid_table td.empty-text'), 'Empty text')
        MahoHelper.check(empty.getText().toLowerCase().contains('no records found'), 'Khong hien No records found')
        MahoHelper.check(h.must(By.cssSelector('#cmsPageGrid td.pager'), 'Pager').getText().contains('0 items'), 'Pager khong hien 0 items')
    })

    h.runTC('TC10', 'Reset Filter xoa bo loc', {
        openPages()
        h.fillEl(gridTitleFilter(), 'abc_filter')
        h.clickSearchBtn('#cmsPageGrid')
        h.resetFilterIfPresent('#cmsPageGrid')
        MahoHelper.check((gridTitleFilter().getAttribute('value') ?: '') == '', 'Bo loc Title chua duoc xoa')
    })

    h.runTC('TC11', 'Sap xep theo cot Title', {
        openPages()
        WebElement hdr = h.must(By.xpath("//*[@id='cmsPageGrid_table']//thead//*[normalize-space(.)='Title']"), 'Header Title')
        h.clickEl(hdr); h.waitIdle(5000)
        MahoHelper.check(gridRows().size() > 0, 'Mat du lieu sau sort lan 1')
        hdr = h.must(By.xpath("//*[@id='cmsPageGrid_table']//thead//*[normalize-space(.)='Title']"), 'Header Title')
        h.clickEl(hdr); h.waitIdle(5000)
        MahoHelper.check(gridRows().size() > 0, 'Mat du lieu sau sort lan 2')
    })

    h.runTC('TC12', 'Loc theo Status = Enabled', {
        openPages()
        h.selectByLabel(h.must(By.cssSelector('#cmsPageGrid select[name="is_active"]'), 'Status select'), 'Enabled')
        h.clickSearchBtn('#cmsPageGrid')
        List<WebElement> cells = drv().findElements(By.cssSelector('#cmsPageGrid_table tbody tr td:nth-child(5)'))
        MahoHelper.check(!cells.isEmpty() && cells.every { it.getText().trim() == 'Enabled' }, 'Co dong khong phai Enabled')
    })

    h.runTC('TC13', 'Link Preview co trong moi dong', {
        openPages()
        WebElement link = gridRows()[0].findElement(By.xpath(".//a[normalize-space(.)='Preview']"))
        MahoHelper.check(link.isDisplayed(), 'Khong thay link Preview')
    })

    h.runTC('TC14', 'Click Add mo form New Page voi du nut', {
        openPages(); openAddPage()
        h.mustHeaderBtn('Back', 6)
        for (String b : ['Reset', 'Save', 'Save and Continue']) {
            h.mustHeaderBtn("^\\s*${b}\\s*\$", 6)
        }
    })

    h.runTC('TC15', 'Sidebar co du 4 tab', {
        openPages(); openAddPage()
        for (String t : ['Page Information', 'Content', 'Design', 'Meta Data']) {
            h.must(By.xpath("//*[@id='page_tabs']//a[normalize-space(.)='${t}']"), "Tab ${t}", 6)
        }
    })

    h.runTC('TC16', 'Tab Page Information: field mac dinh', {
        openPages(); openAddPage()
        titleInput(); urlKeyInput()
        h.expectText('Relative to Website Base URL', 6)
        MahoHelper.check(h.must(By.cssSelector('select[name="is_active"]'), 'is_active').getAttribute('value') == '1', 'Status mac dinh khong phai 1')
    })

    h.runTC('TC17', 'Store View co All Store Views, English, Maison Maho, Voltline', {
        openPages(); openAddPage()
        String txt = h.must(By.cssSelector('select[name="stores[]"]'), 'Store View').getText()
        for (String s : ['All Store Views', 'English', 'Maison Maho', 'Voltline']) {
            MahoHelper.check(txt.contains(s), "Store View thieu '${s}'")
        }
    })

    h.runTC('TC18', 'Doi Status sang Disabled', {
        openPages(); openAddPage()
        WebElement st = h.must(By.cssSelector('select[name="is_active"]'), 'is_active')
        h.selectByLabel(st, 'Disabled')
        MahoHelper.check(st.getAttribute('value') == '0', 'Status khong doi sang 0')
    })

    h.runTC('TC19', 'Tab Content: co Content Heading va editor toolbar', {
        openPages(); openAddPage()
        openTab('Content')
        h.must(By.cssSelector('input[name="content_heading"]'), 'Content Heading', 6)
        MahoHelper.check(!drv().findElements(By.xpath("//option[contains(.,'Paragraph')]")).isEmpty(), 'Thieu option Paragraph')
    })

    h.runTC('TC20', 'Tab Design: Layout mac dinh 1 column', {
        openPages(); openAddPage()
        openTab('Design')
        h.expectText('Page Layout', 6)
        MahoHelper.check(h.must(By.cssSelector('select[name="root_template"]'), 'root_template').getText().contains('1 column'), 'Thieu 1 column')
        h.expectText('Custom Design', 6)
    })

    h.runTC('TC21', 'Tab Meta Data: Keywords, Description, Robots', {
        openPages(); openAddPage()
        openTab('Meta Data')
        h.must(By.cssSelector('textarea[name="meta_keywords"]'), 'meta_keywords', 6)
        h.must(By.cssSelector('textarea[name="meta_description"]'), 'meta_description', 6)
        h.must(By.cssSelector('select[name="meta_robots"]'), 'meta_robots', 6)
    })

    h.runTC('TC22', 'Nut Back quay lai Manage Pages', {
        openPages(); openAddPage()
        h.clickHeaderBtn('Back', 6)
        h.expectText('Manage Pages', 8)
    })

    h.runTC('TC23', 'Nut Reset xoa du lieu da nhap', {
        openPages(); openAddPage()
        h.fillEl(titleInput(), 'Du lieu tam')
        h.clickHeaderBtn('^\\s*Reset\\s*$', 6)
        h.waitIdle(6000)
        MahoHelper.check((titleInput().getAttribute('value') ?: '') == '', 'Reset khong xoa Title')
    })

    h.runTC('TC24', 'Save khi de trong Page Title -> bao required', {
        openPages(); openAddPage()
        h.clickHeaderBtn('^\\s*Save\\s*$', 6)
        h.expectText('New Page', 6)
        MahoHelper.check(h.isBlocked('required|URL key contains capital letters or disallowed symbols'), 'Khong bao loi required')
    })

    h.runTC('TC25', 'Tao page thanh cong voi du lieu hop le', {
        openPages(); openAddPage()
        String id = MahoHelper.uid()
        String title = "QA Page ${id}"
        h.fillEl(titleInput(), title)
        h.fillEl(urlKeyInput(), "qa-page-${id}")
        h.selectByLabel(h.must(By.cssSelector('select[name="stores[]"]'), 'Store View'), 'All Store Views')
        fillContent()
        h.clickHeaderBtn('^\\s*Save\\s*$', 6)
        h.expectSaved(15)
        h.fillEl(gridTitleFilter(), title)
        h.clickSearchBtn('#cmsPageGrid')
        MahoHelper.check(gridRows()[0].getText().contains(title), 'Page moi tao khong xuat hien tren grid')
    })

    h.runTC('TC26', 'Save and Continue o lai trang edit', {
        openPages(); openAddPage()
        String id = MahoHelper.uid()
        String title = "QA Continue ${id}"
        h.fillEl(titleInput(), title)
        h.fillEl(urlKeyInput(), "qa-continue-${id}")
        h.selectByLabel(h.must(By.cssSelector('select[name="stores[]"]'), 'Store View'), 'All Store Views')
        fillContent()
        h.clickHeaderBtn('^\\s*Save and Continue', 6)
        h.expectSaved(15)
        h.expectText('Edit Page|QA Continue', 8)
    })

    h.runTC('TC27', 'Tao page voi du Content, Meta Data', {
        openPages(); openAddPage()
        String id = MahoHelper.uid()
        h.fillEl(titleInput(), "QA Full ${id}")
        h.fillEl(urlKeyInput(), "qa-full-${id}")
        h.selectByLabel(h.must(By.cssSelector('select[name="stores[]"]'), 'Store View'), 'All Store Views')
        fillContent('Noi dung day du de test')
        h.fillEl(h.must(By.cssSelector('input[name="content_heading"]'), 'Content Heading'), 'Heading test')
        openTab('Meta Data')
        h.fillEl(h.must(By.cssSelector('textarea[name="meta_keywords"]'), 'meta_keywords'), 'qa, katalon')
        h.fillEl(h.must(By.cssSelector('textarea[name="meta_description"]'), 'meta_description'), 'Mo ta tu dong test')
        h.clickHeaderBtn('^\\s*Save\\s*$', 6)
        h.expectSaved(15)
    })

    h.runTC('TC28', 'Tao page trung URL Key cung store -> bao loi', {
        openPages(); openAddPage()
        h.fillEl(titleInput(), "QA Dup ${MahoHelper.uid()}")
        h.fillEl(urlKeyInput(), 'no-route')
        h.selectByLabel(h.must(By.cssSelector('select[name="stores[]"]'), 'Store View'), 'All Store Views')
        fillContent()
        h.clickHeaderBtn('^\\s*Save\\s*$', 6)
        h.expectText('already exists', 15)
    })
} finally {
    h.closeBrowserSafe()
    h.finishReport(true)
}

