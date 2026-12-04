import maho.MahoHelper
import org.openqa.selenium.*
import org.openqa.selenium.support.ui.Select

import java.util.regex.Pattern

/**
 * 23130072 - Nguyen Tan Dung - ASM8
 * Module 2: Customer Reviews (RVW-1 .. RVW-29) = 29 TCs
 */
MahoHelper h = new MahoHelper('23130072_Dung_CustomerReviews')
def drv = { h.drv() }

String TS = String.valueOf(System.currentTimeMillis())[-6..-1]
String R_SHARED = "AutoTester${TS}"
String STORE_SEL = 'select[name="select_stores[]"]'

def gotoReviews = {
    h.goToRoute('catalog_product_review')
    h.mustHeaderBtn('^\\s*Add', 10)
}

def pickStore = {
    WebElement sel = h.findVisible(By.cssSelector(STORE_SEL), 2)
    if (sel == null) return
    Select s = new Select(sel)
    def opt = s.options.find { it.isEnabled() && it.text.toLowerCase().contains('default store view') }
        ?: s.options.find { it.isEnabled() && (it.getAttribute('value') ?: '').trim() != '' }
    if (opt != null) {
        s.selectByValue(opt.getAttribute('value'))
        h.js("arguments[0].dispatchEvent(new Event('change',{bubbles:true}));", sel)
        h.waitIdle(5000)
    }
}

def rateAll = {
    WebElement sv = h.findAttached(By.id('save_button'), 2)
    if (sv != null) {
        long end = System.currentTimeMillis() + 8000L
        while (System.currentTimeMillis() < end && !sv.isEnabled()) Thread.sleep(150)
    }
    List<WebElement> rows = drv().findElements(By.cssSelector('#product-review-table tbody tr'))
    for (WebElement row : rows) {
        List<WebElement> radios = row.findElements(By.cssSelector('input[type="radio"]'))
        if (!radios.isEmpty()) {
            h.clickEl(radios[-1])
        }
    }
}

def selectProduct = {
    WebElement row = h.must(By.cssSelector('table.data tbody tr'), 'Product row', 20)
    h.clickEl(row)
    h.must(By.cssSelector('[name="nickname"]'), 'Review nickname input', 15)
}

def fillReview = { Map o = [:] ->
    Map d = [nickname: R_SHARED, title: 'Great pen', detail: 'Chat luong tot, dung rat on', status: 'Approved'] + o
    if (!d.noStore) pickStore()
    h.selectByLabel(h.must(By.cssSelector('[name="status_id"]'), 'status_id'), d.status as String)
    h.fillEl(h.must(By.cssSelector('[name="nickname"]'), 'nickname'), d.nickname as String)
    h.fillEl(h.must(By.cssSelector('[name="title"]'), 'title'), d.title as String)
    h.fillEl(h.must(By.cssSelector('[name="detail"]'), 'detail'), d.detail as String)
    rateAll()
}

def newReviewForm = { Map o = null ->
    gotoReviews()
    h.clickHeaderBtn('^\\s*Add', 8)
    selectProduct()
    if (o != null) fillReview(o)
}

def createReview = { Map o = [:] ->
    newReviewForm(o)
    h.clickHeaderBtn('^\\s*Save(?! As)', 8)
    h.mustHeaderBtn('^\\s*Add', 10)
}

def reviewRows = { String nick ->
    gotoReviews()
    h.resetFilterIfPresent()
    h.filterGridByHeader('table.data', 'Nickname', nick)
    return drv().findElements(By.cssSelector('table.data tbody tr')).findAll { it.isDisplayed() && it.getText().contains(nick) }
}

def openReview = { String nick ->
    List<WebElement> rows = reviewRows(nick)
    MahoHelper.check(!rows.isEmpty(), "Khong tim thay review cua '${nick}'")
    WebElement td = rows[0].findElements(By.tagName('td')).find { it.getText().contains(nick) }
    h.clickEl(td)
    MahoHelper.check(h.must(By.cssSelector('[name="nickname"]'), 'nickname').getAttribute('value') == nick, 'Nickname khong khop')
}

def massAction = { String label, String status = null ->
    h.selectByLabel(h.must(By.cssSelector('select[id$="massaction-select"]'), 'massaction select'), label)
    if (status) {
        h.selectByLabel(h.must(By.cssSelector('[id$="massaction-form-additional"] select'), 'massaction status'), status)
    }
}

def cleanReviews = {
    for (int k = 0; k < 4; k++) {
        gotoReviews()
        h.resetFilterIfPresent()
        h.filterGridByHeader('table.data', 'Nickname', TS)
        List<WebElement> boxes = drv().findElements(By.cssSelector('table.data tbody tr input[type="checkbox"]')).findAll { it.isDisplayed() }
        if (boxes.isEmpty()) return
        boxes.each { h.setCheckbox(it, true) }
        massAction('Delete')
        h.confirmAction({ h.clickBtn('^\\s*Submit\\s*$', null, 6) }, true)
        h.waitIdle(6000)
    }
}

def requiredCase = { Map o ->
    newReviewForm(o)
    h.clickHeaderBtn('^\\s*Save(?! As)', 6)
    h.expectText('This is a required field\\.', 8)
    h.must(By.cssSelector('[name="nickname"]'), 'nickname', 5)
    MahoHelper.check(!h.hasVisibleText('The review has been saved\\.', 1), 'Khong duoc saved')
}

h.openAndLogin()
try {
    createReview([:])

    h.runTC('RVW-1', 'Kiem tra hien thi trang danh sach All Reviews', {
        gotoReviews()
        h.expectText('All Reviews', 8)
        List<String> hdrs = h.gridHeaders('table.data').collect { it.toLowerCase() }
        for (String k : ['id', 'created on', 'status', 'title', 'nickname', 'review', 'type', 'product name', 'product sku']) {
            MahoHelper.check(hdrs.any { it.startsWith(k) }, "Thieu cot ${k}")
        }
        for (String b : ['Search', 'Reset Filter', 'Submit']) {
            h.mustBtn("^\\s*${b}\\s*\$", null, 6)
        }
        h.expectText('0 selected', 6)
    })

    h.runTC('RVW-2', 'Kiem tra hien thi luoi chon san pham khi them review', {
        gotoReviews()
        h.clickHeaderBtn('^\\s*Add', 8)
        h.expectText('Add New Review', 8)
        h.must(By.cssSelector('table.data tbody tr'), 'Product row', 20)
        List<String> hdrs = h.gridHeaders('table.data').collect { it.toLowerCase() }
        for (String k : ['id', 'name', 'sku', 'price', 'qty', 'status']) {
            MahoHelper.check(hdrs.any { it.startsWith(k) }, "Thieu cot ${k}")
        }
        h.mustHeaderBtn('^\\s*Back', 6)
        MahoHelper.check(h.findHeaderBtn('^\\s*Save(?! As)', 1) == null, 'Save khong duoc hien khi chua chon SP')
    })

    h.runTC('RVW-3', 'Kiem tra hien thi form review sau khi chon san pham', {
        newReviewForm(null)
        h.expectText('Review Details', 8)
        String opts = h.must(By.cssSelector('[name="status_id"]'), 'status_id').getText()
        for (String s : ['Approved', 'Pending', 'Not Approved']) {
            MahoHelper.check(opts.contains(s), "Thieu status ${s}")
        }
        for (String f : ['nickname', 'title', 'detail']) h.must(By.cssSelector("[name='${f}']"), f)
        h.mustHeaderBtn('^\\s*Back', 6)
        h.mustHeaderBtn('^\\s*Reset\\s*$', 6)
        h.mustHeaderBtn('^\\s*Save(?! As)', 6)
    })

    h.runTC('RVW-4', 'Them review voi du lieu hop le', {
        String nick = "AutoNew${TS}"
        newReviewForm([nickname: nick])
        h.clickHeaderBtn('^\\s*Save(?! As)', 8)
        h.expectText('The review has been saved\\.', 10)
        String rowTxt = reviewRows(nick)[0].getText()
        MahoHelper.check(rowTxt.contains('Great pen') && rowTxt.contains('Approved') && rowTxt.contains('Administrator'), 'Thieu thong tin review moi')
    })

    h.runTC('RVW-5', 'Them review khi de trong Nickname', { requiredCase([nickname: '']) })
    h.runTC('RVW-6', 'Them review khi de trong Summary of Review', { requiredCase([title: '']) })
    h.runTC('RVW-7', 'Them review khi de trong noi dung Review', { requiredCase([detail: '']) })

    h.runTC('RVW-8', 'Them review khi khong chon Visible In', {
        newReviewForm(null)
        if (drv().findElements(By.cssSelector(STORE_SEL)).isEmpty()) return
        fillReview([noStore: true])
        h.clickHeaderBtn('^\\s*Save(?! As)', 6)
        h.expectText('This is a required field\\.', 8)
        MahoHelper.check(!h.hasVisibleText('The review has been saved\\.', 1), 'Khong duoc saved')
    })

    h.runTC('RVW-9', 'Them review voi Status = Pending', {
        String nick = "AutoPending${TS}"
        createReview([nickname: nick, status: 'Pending'])
        MahoHelper.check(reviewRows(nick)[0].getText().contains('Pending'), 'Khong thay Pending')
        h.goToRoute('catalog_product_review/pending')
        h.resetFilterIfPresent()
        h.filterGridByHeader('table.data', 'Nickname', nick)
        MahoHelper.check(!h.gridDataRows('table.data').findAll { it.getText().contains(nick) }.isEmpty(), 'Khong thay trong Pending Reviews')
    })

    h.runTC('RVW-10', 'Bam nut Back khi dang them review', {
        String nick = "AutoBack${TS}"
        newReviewForm([nickname: nick])
        h.clickHeaderBtn('^\\s*Back', 6)
        h.mustHeaderBtn('^\\s*Add', 8)
        reviewRows(nick)
        h.expectText('No records found\\.', 8)
    })

    h.runTC('RVW-11', 'Mo form sua review tu danh sach', {
        openReview(R_SHARED)
        h.expectText('Edit Review', 8)
        MahoHelper.check(h.must(By.cssSelector('[name="title"]'), 'title').getAttribute('value') == 'Great pen', 'Title khong khop')
        h.expectText('Guest', 6)
        for (String b : ['Back', 'Reset', 'Delete', 'Save']) h.mustHeaderBtn(b, 6)
    })

    h.runTC('RVW-12', 'Sua Summary va noi dung Review', {
        String nick = "AutoEdit12${TS}"
        createReview([nickname: nick])
        openReview(nick)
        h.fillEl(h.must(By.cssSelector('[name="title"]'), 'title'), 'Great pen edited')
        h.fillEl(h.must(By.cssSelector('[name="detail"]'), 'detail'), 'Noi dung da sua')
        rateAll()
        h.clickHeaderBtn('^\\s*Save(?! As)', 8)
        h.expectText('The review has been saved\\.', 10)
        String r = reviewRows(nick)[0].getText()
        MahoHelper.check(r.contains('Great pen edited') && r.contains('Noi dung da sua'), 'Noi dung sau sua khong khop')
    })

    h.runTC('RVW-13', 'Doi trang thai review sang Not Approved', {
        String nick = "AutoEdit13${TS}"
        createReview([nickname: nick])
        openReview(nick)
        h.selectByLabel(h.must(By.cssSelector('[name="status_id"]'), 'status_id'), 'Not Approved')
        rateAll()
        h.clickHeaderBtn('^\\s*Save(?! As)', 8)
        h.expectText('The review has been saved\\.', 10)
        MahoHelper.check(reviewRows(nick)[0].getText().contains('Not Approved'), 'Chua doi sang Not Approved')
    })

    h.runTC('RVW-14', 'Sua review nhung xoa trong Nickname', {
        openReview(R_SHARED)
        h.fillEl(h.must(By.cssSelector('[name="nickname"]'), 'nickname'), '')
        h.clickHeaderBtn('^\\s*Save(?! As)', 6)
        h.expectText('This is a required field\\.', 8)
        MahoHelper.check(!h.hasVisibleText('The review has been saved\\.', 1), 'Khong duoc saved')
        MahoHelper.check(!reviewRows(R_SHARED).isEmpty(), 'Review goc bi mat')
    })

    h.runTC('RVW-15', 'Xoa review - chon Cancel o hop xac nhan', {
        openReview(R_SHARED)
        boolean seen = h.confirmAction({ h.clickHeaderBtn('^\\s*Delete', 6) }, false)
        MahoHelper.check(seen, 'Khong thay hop xac nhan')
        h.expectText('Edit Review', 6)
        MahoHelper.check(!reviewRows(R_SHARED).isEmpty(), 'Review bi xoa du da Cancel')
    })

    h.runTC('RVW-16', 'Xoa review - xac nhan xoa', {
        String nick = "AutoDel16${TS}"
        createReview([nickname: nick])
        openReview(nick)
        boolean seen = h.confirmAction({ h.clickHeaderBtn('^\\s*Delete', 6) }, true)
        MahoHelper.check(seen, 'Khong thay hop xac nhan')
        h.expectDeleted(10)
        reviewRows(nick)
        h.expectText('No records found\\.', 8)
    })

    h.runTC('RVW-17', 'Cap nhat trang thai hang loat (mass action Update Status)', {
        String nick = "AutoMassU${TS}"
        createReview([nickname: nick, status: 'Pending'])
        List<WebElement> rows = reviewRows(nick)
        h.setCheckbox(rows[0].findElement(By.cssSelector('input[type="checkbox"]')), true)
        h.expectText('1 selected', 6)
        massAction('Update Status', 'Approved')
        h.clickBtn('^\\s*Submit\\s*$', null, 6)
        h.expectText('Total of 1 record\\(s\\) have been updated\\.', 10)
        MahoHelper.check(reviewRows(nick)[0].getText().contains('Approved'), 'Chua doi sang Approved')
    })

    h.runTC('RVW-18', 'Xoa hang loat (mass action Delete)', {
        String nick = "AutoMassD${TS}"
        createReview([nickname: nick])
        List<WebElement> rows = reviewRows(nick)
        h.setCheckbox(rows[0].findElement(By.cssSelector('input[type="checkbox"]')), true)
        h.expectText('1 selected', 6)
        massAction('Delete')
        boolean seen = h.confirmAction({ h.clickBtn('^\\s*Submit\\s*$', null, 6) }, true)
        MahoHelper.check(seen, 'Khong thay hop xac nhan')
        h.expectText('Total of 1 record\\(s\\) have been deleted\\.', 10)
        reviewRows(nick)
        h.expectText('No records found\\.', 8)
    })

    h.runTC('RVW-19', 'Loc danh sach theo Title co ket qua', {
        createReview([nickname: "AutoCase${TS}", title: 'Case is metal'])
        gotoReviews()
        h.resetFilterIfPresent()
        h.filterGridByHeader('table.data', 'Title', 'Case is metal')
        List<WebElement> rows = h.gridDataRows('table.data')
        MahoHelper.check(!rows.isEmpty() && rows.every { it.getText().toLowerCase().contains('case is metal') }, 'Ket qua loc Title khong khop')
    })

    h.runTC('RVW-20', 'Loc danh sach voi tu khoa khong ton tai', {
        gotoReviews(); h.resetFilterIfPresent()
        h.filterGridByHeader('table.data', 'Title', 'xyzabc123')
        h.expectText('No records found\\.', 8)
    })

    h.runTC('RVW-21', 'Them review voi Status = Not Approved', {
        String nick = "AutoNotApproved${TS}"
        createReview([nickname: nick, status: 'Not Approved'])
        MahoHelper.check(reviewRows(nick)[0].getText().contains('Not Approved'), 'Khong thay Not Approved')
    })

    h.runTC('RVW-22', 'Them review voi Nickname chua the HTML', {
        String nick = "<i>Tester${TS}</i>"
        createReview([nickname: nick])
        reviewRows(nick)
        h.expectText(Pattern.quote(nick), 8)
    })

    h.runTC('RVW-23', 'Them review voi noi dung nhieu dong', {
        String nick = "AutoMulti${TS}"
        createReview([nickname: nick, detail: 'Dong mot\nDong hai'])
        openReview(nick)
        String val = h.must(By.cssSelector('[name="detail"]'), 'detail').getAttribute('value') ?: ''
        MahoHelper.check((val =~ /Dong mot\s+Dong hai/).find(), "Noi dung nhieu dong khong khop: ${val}")
    })

    h.runTC('RVW-24', 'Loc luoi chon san pham theo ten khi them review', {
        gotoReviews()
        h.clickHeaderBtn('^\\s*Add', 8)
        WebElement first = h.must(By.cssSelector('table.data tbody tr'), 'Product row', 20)
        int i = h.gridColIndex('table.data', 'Name')
        String name = first.findElements(By.tagName('td'))[i].getText().trim()
        MahoHelper.check(name.length() > 0, 'Ten san pham rong')
        h.filterGridByHeader('table.data', 'Name', name)
        List<WebElement> rows = h.gridDataRows('table.data')
        MahoHelper.check(!rows.isEmpty() && rows.every { it.getText().toLowerCase().contains(name.toLowerCase()) }, 'Ket qua loc SP khong khop')
    })

    h.runTC('RVW-25', 'Sua Nickname cua review', {
        String nick = "AutoNick25${TS}", ed = "AutoTesterEdited${TS}"
        createReview([nickname: nick])
        openReview(nick)
        h.fillEl(h.must(By.cssSelector('[name="nickname"]'), 'nickname'), ed)
        rateAll()
        h.clickHeaderBtn('^\\s*Save(?! As)', 8)
        h.expectText('The review has been saved\\.', 10)
        MahoHelper.check(reviewRows(ed)[0].getText().contains(ed), 'Nickname moi khong duoc luu')
    })

    h.runTC('RVW-26', 'Sua review nhung xoa trong Summary of Review', {
        openReview(R_SHARED)
        h.fillEl(h.must(By.cssSelector('[name="title"]'), 'title'), '')
        h.clickHeaderBtn('^\\s*Save(?! As)', 6)
        h.expectText('This is a required field\\.', 8)
        MahoHelper.check(!h.hasVisibleText('The review has been saved\\.', 1), 'Khong duoc saved')
        MahoHelper.check(reviewRows(R_SHARED)[0].getText().contains('Great pen'), 'Title goc bi mat')
    })

    h.runTC('RVW-27', 'Sua review roi bam Back (khong luu)', {
        openReview(R_SHARED)
        h.fillEl(h.must(By.cssSelector('[name="title"]'), 'title'), 'Khong luu')
        h.clickHeaderBtn('^\\s*Back', 6)
        h.mustHeaderBtn('^\\s*Add', 8)
        String r = reviewRows(R_SHARED)[0].getText()
        MahoHelper.check(r.contains('Great pen') && !r.contains('Khong luu'), 'Du lieu khong luu bi ghi')
    })

    h.runTC('RVW-28', 'Mass action khi chua chon dong nao', {
        gotoReviews(); h.resetFilterIfPresent()
        massAction('Delete')
        h.confirmAction({ h.clickBtn('^\\s*Submit\\s*$', null, 6) }, true)
        MahoHelper.check((h.lastAlertText + ' ' + h.bodyText()).toLowerCase().contains('please select items'), 'Khong thay thong bao Please select items')
        MahoHelper.check(!h.hasVisibleText('have been deleted', 1), 'Khong duoc bao da xoa')
    })

    h.runTC('RVW-29', 'Loc danh sach theo Status = Pending', {
        createReview([nickname: "AutoPend29${TS}", status: 'Pending'])
        gotoReviews(); h.resetFilterIfPresent()
        h.filterGridByHeader('table.data', 'Status', 'Pending')
        List<WebElement> rows = h.gridDataRows('table.data')
        MahoHelper.check(!rows.isEmpty() && rows.every { it.getText().toLowerCase().contains('pending') }, 'Co dong khong phai Pending')
    })
} finally {
    try { cleanReviews() } catch (Throwable ignored) { }
    h.closeBrowserSafe()
    h.finishReport(true)
}

