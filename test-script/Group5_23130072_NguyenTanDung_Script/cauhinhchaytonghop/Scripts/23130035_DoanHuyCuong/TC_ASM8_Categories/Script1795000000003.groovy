import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI
import maho.MahoHelper
import org.openqa.selenium.*

import java.util.regex.Pattern

/**
 * 23130035 - Doan Huy Cuong - ASM8
 * Module: Catalog > Categories (TC_CAT_01 .. TC_CAT_27) = 27 TCs
 */
MahoHelper h = new MahoHelper('23130035_Cuong_Categories')
def drv = { h.drv() }

def newCat = { Map ov = [:] ->
    String id = MahoHelper.uid()
    return ([
        name           : "Auto Category ${id}",
        description    : 'Mo ta danh muc tu dong',
        urlKey         : "auto-category-${id}",
        metaTitle      : "Meta title ${id}",
        metaDescription: "Meta description ${id}",
        active         : 'Yes'
    ] + ov)
}

def openCategories = {
    h.goToMenu('Catalog', 'Categories')
    h.must(By.id('add_subcategory_button'), 'Add Subcategory button', 15)
}

def treeNodes = { -> drv().findElements(By.cssSelector('#tree-div li')) }
def openFoldersCount = { -> drv().findElements(By.cssSelector('#tree-div details[open]')).size() }

def findNode = { String namePattern ->
    Pattern p = Pattern.compile(namePattern, Pattern.CASE_INSENSITIVE)
    long end = System.currentTimeMillis() + 10000L
    while (true) {
        for (WebElement el : drv().findElements(By.cssSelector('#tree-div .label'))) {
            if (el.isDisplayed() && p.matcher((el.getText() ?: '').trim()).find()) {
                return el
            }
        }
        if (System.currentTimeMillis() >= end) return null
        Thread.sleep(200)
    }
}

def mustNode = { String namePattern ->
    WebElement el = findNode(namePattern)
    if (el == null) throw new AssertionError("Khong tim thay category node: ${namePattern}")
    return el
}

def nameInput = { -> h.must(By.cssSelector('[name="general[name]"]'), 'Category Name input', 10) }
def isActiveSelect = { -> h.must(By.cssSelector('[name="general[is_active]"]'), 'Is Active select', 8) }
def urlKeyInput = { -> h.must(By.cssSelector('[name="general[url_key]"]'), 'URL Key input', 8) }
def metaTitleInput = { -> h.must(By.cssSelector('[name="general[meta_title]"]'), 'Meta Title input', 8) }
def metaDescInput = { -> h.must(By.cssSelector('[name="general[meta_description]"]'), 'Meta Description input', 8) }

def selectNode = { String namePattern ->
    WebElement lbl = mustNode(namePattern)
    h.clickEl(lbl)
    h.waitIdle(8000)
    Pattern p = Pattern.compile(namePattern, Pattern.CASE_INSENSITIVE)
    long end = System.currentTimeMillis() + 10000L
    while (System.currentTimeMillis() < end) {
        try {
            String v = (nameInput().getAttribute('value') ?: '').trim()
            if (p.matcher(v).find()) return
        } catch (Throwable ignored) {
        }
        Thread.sleep(200)
    }
    throw new AssertionError("Form category khong cap nhat sang node '${namePattern}'")
}

def startSubcategory = { String parent = 'Default Category' ->
    selectNode(Pattern.quote(parent))
    WebElement addSub = h.must(By.id('add_subcategory_button'), 'Add Subcategory', 10)
    h.clickEl(addSub)
    h.waitIdle(8000)
    long end = System.currentTimeMillis() + 10000L
    while (System.currentTimeMillis() < end) {
        if ((nameInput().getAttribute('value') ?: '') == '') return
        Thread.sleep(200)
    }
    throw new AssertionError('Form Add Subcategory khong rong sau khi click')
}

def fillCategory = { Map d ->
    h.openTab('General Information')
    if (d.containsKey('name')) h.fillEl(nameInput(), d.name as String)
    if (d.active) h.selectByLabel(isActiveSelect(), d.active as String)
    if (d.description != null) {
        WebElement desc = h.findVisible(By.cssSelector('[name="general[description]"]'), 1)
        if (desc != null) h.fillEl(desc, d.description as String)
    }
    if (d.urlKey != null) {
        WebElement uk = h.findVisible(By.cssSelector('[name="general[url_key]"]'), 1)
        if (uk != null) h.fillEl(uk, d.urlKey as String)
    }
    if (d.metaTitle != null) {
        WebElement mt = h.findVisible(By.cssSelector('[name="general[meta_title]"]'), 1)
        if (mt != null) h.fillEl(mt, d.metaTitle as String)
    }
    if (d.metaDescription != null) {
        WebElement md = h.findVisible(By.cssSelector('[name="general[meta_description]"]'), 1)
        if (md != null) h.fillEl(md, d.metaDescription as String)
    }
}

def saveCategory = { ->
    h.clickBtn('^\\s*Save\\s*$', null, 8)
    h.waitIdle(8000)
    h.pause(500)
}

def createSubcategory = { Map d ->
    startSubcategory('Default Category')
    fillCategory(d)
    saveCategory()
}

h.openAndLogin()
try {
    h.runTC('TC_CAT_01', 'Mo trang Manage Categories thanh cong', {
        openCategories()
        MahoHelper.check(drv().getCurrentUrl().contains('catalog_category'), 'URL khong chua catalog_category')
        MahoHelper.check(h.findVisible(By.id('add_subcategory_button'), 5) != null, 'Thieu nut Add Subcategory')
    })

    h.runTC('TC_CAT_02', 'Cay danh muc hien thi it nhat 1 node', {
        openCategories()
        MahoHelper.check(treeNodes().size() > 0, 'Cay danh muc khong co node nao')
    })

    h.runTC('TC_CAT_03', 'Hien thi nut Add Root Category va Add Subcategory', {
        openCategories()
        h.must(By.id('add_root_category_button'), 'Add Root Category button', 6)
        h.must(By.id('add_subcategory_button'), 'Add Subcategory button', 6)
    })

    h.runTC('TC_CAT_04', 'Expand All mo rong toan bo cay', {
        openCategories()
        h.clickEl(h.must(By.xpath("//*[contains(translate(normalize-space(.),'ABCDEFGHIJKLMNOPQRSTUVWXYZ','abcdefghijklmnopqrstuvwxyz'),'collapse all')]"), 'Collapse All'))
        int before = openFoldersCount()
        h.clickEl(h.must(By.xpath("//*[contains(translate(normalize-space(.),'ABCDEFGHIJKLMNOPQRSTUVWXYZ','abcdefghijklmnopqrstuvwxyz'),'expand all')]"), 'Expand All'))
        h.pause(600)
        int after = openFoldersCount()
        MahoHelper.check(after >= before && after > 0, "Expand All khong mo rong cay (before=${before}, after=${after})")
    })

    h.runTC('TC_CAT_05', 'Collapse All thu gon cay', {
        openCategories()
        h.clickEl(h.must(By.xpath("//*[contains(translate(normalize-space(.),'ABCDEFGHIJKLMNOPQRSTUVWXYZ','abcdefghijklmnopqrstuvwxyz'),'expand all')]"), 'Expand All'))
        h.pause(400)
        int expanded = openFoldersCount()
        h.clickEl(h.must(By.xpath("//*[contains(translate(normalize-space(.),'ABCDEFGHIJKLMNOPQRSTUVWXYZ','abcdefghijklmnopqrstuvwxyz'),'collapse all')]"), 'Collapse All'))
        h.pause(400)
        int collapsed = openFoldersCount()
        MahoHelper.check(collapsed <= expanded, "Collapse All khong thu gon cay (expanded=${expanded}, collapsed=${collapsed})")
    })

    h.runTC('TC_CAT_06', 'Click vao node hien thi form chi tiet danh muc', {
        openCategories()
        selectNode('Default Category')
        MahoHelper.check((nameInput().getAttribute('value') ?: '').trim().length() > 0, 'O Name rong')
    })

    h.runTC('TC_CAT_07', 'Form co du cac tab chinh', {
        openCategories()
        selectNode('Default Category')
        for (String t : ['General Information', 'Display Settings', 'Custom Design', 'Category Products']) {
            h.openTab(t)
        }
    })

    h.runTC('TC_CAT_08', 'Tab General Information co Name, Is Active, URL Key', {
        openCategories()
        Map data = newCat()
        createSubcategory(data)
        selectNode(Pattern.quote(data.name))
        h.openTab('General Information')
        nameInput(); isActiveSelect(); urlKeyInput()
    })

    h.runTC('TC_CAT_09', 'Add Subcategory hien thi form trong', {
        openCategories()
        startSubcategory('Default Category')
        MahoHelper.check(nameInput().getAttribute('value') == '', 'Form Add Subcategory khong trong')
    })

    h.runTC('TC_CAT_10', 'Them danh muc con voi du lieu hop le', {
        openCategories()
        Map data = newCat()
        createSubcategory(data)
        h.expectText('category has been saved', 10)
        mustNode(Pattern.quote(data.name))
    })

    h.runTC('TC_CAT_11', 'Them danh muc de trong Name -> bao loi bat buoc', {
        openCategories()
        startSubcategory('Default Category')
        fillCategory([name: '', active: 'Yes'])
        saveCategory()
        MahoHelper.check(h.isBlocked('this is a required field|required'), 'Khong bao loi required khi de trong Name')
    })

    h.runTC('TC_CAT_12', 'Them danh muc voi trang thai Is Active = No', {
        openCategories()
        Map data = newCat([active: 'No'])
        createSubcategory(data)
        h.expectText('category has been saved', 10)
        selectNode(Pattern.quote(data.name))
        MahoHelper.check(isActiveSelect().getAttribute('value') == '0', 'Is Active khong phai 0 (No)')
    })

    h.runTC('TC_CAT_13', 'Them danh muc voi URL Key tuy chinh', {
        openCategories()
        Map data = newCat()
        createSubcategory(data)
        selectNode(Pattern.quote(data.name))
        MahoHelper.check(urlKeyInput().getAttribute('value') == data.urlKey, 'URL Key khong khop')
    })

    h.runTC('TC_CAT_14', 'Them danh muc voi Meta Title va Meta Description', {
        openCategories()
        Map data = newCat()
        createSubcategory(data)
        selectNode(Pattern.quote(data.name))
        h.openTab('General Information')
        MahoHelper.check(metaTitleInput().getAttribute('value') == data.metaTitle, 'Meta Title khong khop')
        MahoHelper.check(metaDescInput().getAttribute('value') == data.metaDescription, 'Meta Description khong khop')
    })

    h.runTC('TC_CAT_15', 'Them danh muc ten chua ky tu dac biet', {
        openCategories()
        String id = MahoHelper.uid()
        Map data = newCat([name: "!@#\$%^&*()_+ Cat ${id}", urlKey: "special-${id}"])
        createSubcategory(data)
        h.expectText('category has been saved', 10)
    })

    h.runTC('TC_CAT_16', 'Them danh muc ten chua ma script (XSS) khong bi thuc thi', {
        openCategories()
        String id = MahoHelper.uid()
        Map data = newCat([name: "<script>alert('xss')</script>", urlKey: "xss-${id}"])
        createSubcategory(data)
        h.pause(1000)
        String al = h.acceptAnyAlert()
        MahoHelper.check(!al, "Phat hien alert XSS: ${al}")
    })

    h.runTC('TC_CAT_17', 'Them danh muc voi ten rat dai (300 ky tu)', {
        openCategories()
        String id = MahoHelper.uid()
        Map data = newCat([name: 'A' * 300, urlKey: "long-${id}"])
        createSubcategory(data)
        MahoHelper.check(h.hasVisibleText('category has been saved|required|error', 8) || h.isBlocked('required|error'), 'Khong thay ket qua hoac thong bao loi')
    })

    h.runTC('TC_CAT_18', 'Them danh muc trung URL Key voi danh muc da co', {
        openCategories()
        Map first = newCat()
        createSubcategory(first)
        h.expectText('category has been saved', 10)
        createSubcategory(newCat([urlKey: first.urlKey]))
        MahoHelper.check(h.hasVisibleText('category has been saved|already|exist|error', 10), 'Khong co phan hoi khi trung URL Key')
    })

    h.runTC('TC_CAT_19', 'Them Root Category moi', {
        openCategories()
        h.clickEl(h.must(By.id('add_root_category_button'), 'Add Root Category'))
        h.waitIdle(8000)
        Map data = newCat()
        fillCategory([name: data.name, active: 'Yes'])
        saveCategory()
        h.expectText('category has been saved', 10)
    })

    h.runTC('TC_CAT_20', 'Sua ten danh muc va luu thanh cong', {
        openCategories()
        Map data = newCat()
        createSubcategory(data)
        selectNode(Pattern.quote(data.name))
        String newName = "${data.name} EDITED"
        fillCategory([name: newName])
        saveCategory()
        h.expectText('category has been saved', 10)
        mustNode(Pattern.quote(newName))
    })

    h.runTC('TC_CAT_21', 'Doi trang thai danh muc tu Yes sang No', {
        openCategories()
        Map data = newCat([active: 'Yes'])
        createSubcategory(data)
        selectNode(Pattern.quote(data.name))
        fillCategory([active: 'No'])
        saveCategory()
        h.expectText('category has been saved', 10)
        selectNode(Pattern.quote(data.name))
        MahoHelper.check(isActiveSelect().getAttribute('value') == '0', 'Trang thai khong doi sang No')
    })

    h.runTC('TC_CAT_22', 'Nut Reset khoi phuc gia tri ban dau cua form', {
        openCategories()
        Map data = newCat()
        createSubcategory(data)
        selectNode(Pattern.quote(data.name))
        h.fillEl(nameInput(), 'Gia tri tam thoi')
        h.clickBtn('^\\s*Reset\\s*$', null, 6)
        h.waitIdle(8000)
        MahoHelper.check(nameInput().getAttribute('value') == data.name, 'Nut Reset khong khoi phuc gia tri ban dau')
    })

    h.runTC('TC_CAT_23', 'Tab Display Settings hien thi cac tuy chon hien thi', {
        openCategories()
        selectNode('Default Category')
        h.openTab('Display Settings')
        h.expectText('Display Mode|Anchor|Available Product Listing Sort By', 8)
    })

    h.runTC('TC_CAT_24', 'Tab Category Products hien thi grid san pham trong danh muc', {
        openCategories()
        selectNode('Default Category')
        h.openTab('Category Products')
        h.must(By.cssSelector('#catalog_category_products, [id^="catalog_category_products"]'), 'Category Products grid', 8)
    })

    h.runTC('TC_CAT_25', 'Gan san pham vao danh muc moi tao', {
        openCategories()
        Map data = newCat()
        createSubcategory(data)
        selectNode(Pattern.quote(data.name))
        h.openTab('Category Products')
        WebElement grid = h.must(By.cssSelector('#catalog_category_products, [id^="catalog_category_products"]'), 'Category Products grid', 8)
        WebElement selInCat = grid.findElement(By.cssSelector('select[name="in_category"]'))
        h.selectByValue(selInCat, '')
        h.clickSearchBtn('#catalog_category_products')
        WebElement cb = h.mustAttached(By.cssSelector('#catalog_category_products tbody input[type="checkbox"]'), 'Product checkbox', 10)
        h.setCheckbox(cb, true)
        saveCategory()
        h.expectText('category has been saved', 10)
    })

    h.runTC('TC_CAT_26', 'Huy hop thoai xac nhan xoa thi danh muc van con', {
        openCategories()
        Map data = newCat()
        createSubcategory(data)
        selectNode(Pattern.quote(data.name))
        h.confirmAction({ h.clickBtn('^\\s*Delete\\s*$', null, 6) }, false)
        h.pause(600)
        mustNode(Pattern.quote(data.name))
    })

    h.runTC('TC_CAT_27', 'Xoa danh muc thanh cong', {
        openCategories()
        Map data = newCat()
        createSubcategory(data)
        selectNode(Pattern.quote(data.name))
        h.confirmAction({ h.clickBtn('^\\s*Delete\\s*$', null, 6) }, true)
        h.expectText('category has been deleted', 10)
        MahoHelper.check(findNode(Pattern.quote(data.name)) == null, 'Danh muc van con sau khi xoa')
    })
} finally {
    h.closeBrowserSafe()
    h.finishReport(true)
}

