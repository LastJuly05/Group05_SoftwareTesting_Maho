import maho.MahoHelper
import org.openqa.selenium.*

import java.util.regex.Pattern

/**
 * 23130062 - Nguyen Khanh Dinh - ASM8 (CN3)
 * Module: Sales > Gift Cards > Manage Gift Cards (TC01 .. TC30) = 30 TCs
 */
MahoHelper h = new MahoHelper('23130062_Dinh_GiftCards')
def drv = { h.drv() }

def uniqueEmail = { String prefix = 'qa' ->
    return "${prefix}.${MahoHelper.uid()}@example.com"
}

def gridTable = { -> h.must(By.cssSelector('table[id$="_table"], table.data'), 'Gift Cards table', 10) }
def gridRows = { -> gridTable().findElements(By.cssSelector('tbody tr')) }
def gridFilter = { int col1Based ->
    h.must(By.cssSelector("table[id\$='_table'] thead tr:nth-child(2) > *:nth-child(${col1Based}) input, table.data thead tr:nth-child(2) > *:nth-child(${col1Based}) input"), "Filter col ${col1Based}", 8)
}

def openGiftCards = {
    try {
        h.goToMenu('Sales', 'Manage Gift Cards')
    } catch (Throwable ignored) {
        h.goToMenu('Sales', 'Gift Cards')
    }
    h.expectText('Gift Cards', 12)
}

def openAddGiftCard = {
    h.clickHeaderBtn('^\\s*Add\\s*$', 8)
    h.expectText('New Gift Card', 10)
}

def fieldByKey = { String key, String label ->
    WebElement el = h.findVisible(By.cssSelector("input[name*='${key}'], textarea[name*='${key}']"), 1)
    if (el != null) return el
    return h.fieldByLabel(label, 6)
}

def websiteSelect = { -> h.must(By.cssSelector('select[name*="website"]'), 'Website select', 8) }
def balanceInput = { ->
    WebElement el = h.findVisible(By.cssSelector('input[name*="balance"]'), 1)
    if (el != null) return el
    return h.fieldByLabel('Initial Balance|Balance|Amount', 6)
}
def recipientNameInput = { -> fieldByKey('recipient_name', 'Recipient Name') }
def recipientEmailInput = { -> fieldByKey('recipient_email', 'Recipient Email') }

def createGiftCard = { String email, Map opts = [:] ->
    openAddGiftCard()
    h.selectFirstNonEmpty(websiteSelect())
    h.fillEl(balanceInput(), (opts.balance ?: '25') as String)
    h.fillEl(recipientEmailInput(), email)
    if (opts.recipientName) h.fillEl(recipientNameInput(), opts.recipientName as String)
    if (opts.senderName) h.fillEl(fieldByKey('sender_name', 'Sender Name'), opts.senderName as String)
    if (opts.senderEmail) h.fillEl(fieldByKey('sender_email', 'Sender Email'), opts.senderEmail as String)
    if (opts.message) h.fillEl(fieldByKey('message', 'Message'), opts.message as String)
    if (opts.comment) h.fillEl(fieldByKey('admin_comment', 'Admin Comment'), opts.comment as String)
    if (opts.expires) h.fillEl(fieldByKey('expires_at', 'Expires At'), opts.expires as String)
    String btnRe = opts.continueEditing ? '^\\s*Save and Continue' : '^\\s*Save\\s*$'
    h.clickHeaderBtn(btnRe, 8)
    h.expectText('(has been|was) (saved|created)', 15)
}

def findByEmail = { String email ->
    h.fillEl(gridFilter(8), email)
    h.clickSearchBtn(null)
    MahoHelper.check(gridRows()[0].getText().contains(email), "Khong tim thay Gift Card voi email ${email}")
}

def openEditFirstRow = {
    WebElement editLink = gridRows()[0].findElement(By.xpath(".//a[normalize-space(.)='Edit']"))
    h.clickEl(editLink)
    MahoHelper.check(drv().getCurrentUrl().contains('edit'), 'URL khong chua edit')
    h.mustHeaderBtn('Back', 8)
}

def colTexts = { int colIdx1Based ->
    return gridTable().findElements(By.cssSelector("tbody tr td:nth-child(${colIdx1Based})")).collect { (it.getText() ?: '').trim() }
}

h.openAndLogin()
try {
    h.runTC('TC01', 'Hien thi dung tieu de va nut Add', {
        openGiftCards()
        h.expectText('Gift Cards', 6)
        h.mustHeaderBtn('^\\s*Add\\s*$', 6)
    })

    h.runTC('TC02', 'Grid hien thi du cac cot', {
        openGiftCards()
        String head = gridTable().findElement(By.tagName('thead')).getText()
        for (String col : ['ID', 'Code', 'Status', 'Websites', 'Balance', 'Initial Balance', 'Recipient Email', 'Order #', 'Expires', 'Created', 'Action']) {
            MahoHelper.check(head.toLowerCase().contains(col.toLowerCase()), "Thieu cot ${col}")
        }
    })

    h.runTC('TC03', 'Thanh phan trang hien thi tong so items', {
        openGiftCards()
        String pager = h.must(By.cssSelector('td.pager'), 'Pager').getText()
        MahoHelper.check((pager =~ /\d+\s+items?/).find(), "Pager khong co so items: ${pager}")
    })

    h.runTC('TC04', 'Mac dinh 20 dong moi trang', {
        openGiftCards()
        MahoHelper.check(h.must(By.cssSelector('select[name="limit"]'), 'Limit').getAttribute('value') == '20', 'Limit khong phai 20')
        MahoHelper.check(gridRows().size() <= 20, 'So dong vuot qua 20')
    })

    h.runTC('TC05', 'Doi so dong moi trang sang 50', {
        openGiftCards()
        WebElement lim = h.must(By.cssSelector('select[name="limit"]'), 'Limit')
        h.selectByValue(lim, '50')
        h.waitIdle(6000)
        MahoHelper.check(h.must(By.cssSelector('select[name="limit"]'), 'Limit').getAttribute('value') == '50', 'Limit khong doi sang 50')
        MahoHelper.check(gridRows().size() <= 50, 'So dong vuot qua 50')
    })

    h.runTC('TC06', 'Loc theo Recipient Email khong co ket qua', {
        openGiftCards()
        h.fillEl(gridFilter(8), 'zzz_khong_ton_tai_123@example.com')
        h.clickSearchBtn(null)
        WebElement empty = h.must(By.cssSelector('td.empty-text'), 'Empty row', 8)
        MahoHelper.check(empty.getText().toLowerCase().contains('no records found'), 'Khong hien No records found')
        MahoHelper.check(h.must(By.cssSelector('td.pager'), 'Pager').getText().contains('0 items'), 'Pager khong hien 0 items')
    })

    h.runTC('TC07', 'Reset Filter xoa bo loc', {
        openGiftCards()
        h.fillEl(gridFilter(8), 'abc_filter')
        h.clickSearchBtn(null)
        h.resetFilterIfPresent(null)
        MahoHelper.check((gridFilter(8).getAttribute('value') ?: '') == '', 'Bo loc chua duoc xoa')
    })

    h.runTC('TC08', 'Mass action co Select All, Visible, None va bo dem selected', {
        openGiftCards()
        for (String lbl : ['All', 'Visible', 'None']) {
            h.expectText("\\b${lbl}\\b", 6)
        }
        h.clickEl(h.must(By.xpath("//*[normalize-space(.)='None']"), 'None link'))
        h.expectText('\\b0\\s+selected', 6)
    })

    h.runTC('TC09', 'Co dropdown Actions va nut Submit', {
        openGiftCards()
        h.expectText('Actions', 6)
        h.mustBtn('^\\s*Submit\\s*$', null, 6)
    })

    h.runTC('TC10', 'Bo loc Status co cac lua chon', {
        openGiftCards()
        WebElement st = h.must(By.cssSelector('table[id$="_table"] thead tr:nth-child(2) > *:nth-child(4) select, table.data thead tr:nth-child(2) > *:nth-child(4) select'), 'Status select', 8)
        MahoHelper.check(st.findElements(By.tagName('option')).size() > 1, 'Status select co qua it lua chon')
    })

    h.runTC('TC11', 'Bo loc ngay Expires va Created co du 4 o', {
        openGiftCards()
        int cnt = gridTable().findElements(By.cssSelector('thead input[type="date"]')).size()
        MahoHelper.check(cnt == 4, "So o date filter la ${cnt}, ky vong 4")
    })

    h.runTC('TC12', 'Sap xep cot ID dao chieu', {
        openGiftCards()
        createGiftCard(uniqueEmail('qa.sort1'))
        createGiftCard(uniqueEmail('qa.sort2'))
        MahoHelper.check(gridRows().size() > 1, 'Khong du dong de test sort')
        WebElement hdr = gridTable().findElement(By.xpath(".//thead//*[normalize-space(.)='ID']"))
        h.clickEl(hdr); h.waitIdle(6000)
        List<Long> first = colTexts(2).collect { Long.parseLong(it) }
        hdr = gridTable().findElement(By.xpath(".//thead//*[normalize-space(.)='ID']"))
        h.clickEl(hdr); h.waitIdle(6000)
        List<Long> second = colTexts(2).collect { Long.parseLong(it) }
        MahoHelper.check(second[0] != first[0], 'Thu tu ID khong doi chieu sau 2 lan sort')
    })

    h.runTC('TC13', 'Click Add mo form New Gift Card voi du nut', {
        openGiftCards(); openAddGiftCard()
        h.mustHeaderBtn('Back', 6)
        for (String b : ['Reset', 'Save', 'Save and Continue']) {
            h.mustHeaderBtn("^\\s*${b}\\s*\$", 6)
        }
    })

    h.runTC('TC14', 'Sidebar co Gift Card Information va tab General', {
        openGiftCards(); openAddGiftCard()
        h.expectText('Gift Card Information', 6)
        h.openTab('^\\s*General\\s*$')
    })

    h.runTC('TC15', 'Form hien thi du cac field nguoi nhan, nguoi gui, noi dung', {
        openGiftCards(); openAddGiftCard()
        for (String lbl : ['Expires At', 'Recipient Name', 'Recipient Email', 'Sender Name', 'Sender Email', 'Message', 'Admin Comment']) {
            h.fieldByLabel("^${lbl}\$", 6)
        }
    })

    h.runTC('TC16', 'Expires At co goi y de trong neu khong het han', {
        openGiftCards(); openAddGiftCard()
        h.expectText('Leave empty for no expiration', 6)
    })

    h.runTC('TC17', 'Admin Comment co ghi chu dung cho admin', {
        openGiftCards(); openAddGiftCard()
        h.expectText('For admin records', 6)
    })

    h.runTC('TC18', 'Initial Balance hien thi don vi tien te USD', {
        openGiftCards(); openAddGiftCard()
        MahoHelper.check(h.bodyText().contains('[USD]'), 'Khong thay don vi [USD]')
    })

    h.runTC('TC19', 'Nut Back quay lai grid Gift Cards', {
        openGiftCards(); openAddGiftCard()
        h.clickHeaderBtn('Back', 6)
        h.expectText('Gift Cards', 8)
    })

    h.runTC('TC20', 'Nut Reset xoa du lieu da nhap', {
        openGiftCards(); openAddGiftCard()
        h.fillEl(recipientNameInput(), 'Du lieu tam')
        h.clickHeaderBtn('^\\s*Reset\\s*$', 6)
        h.waitIdle(5000)
        MahoHelper.check((recipientNameInput().getAttribute('value') ?: '') == '', 'Reset khong xoa du lieu')
    })

    h.runTC('TC21', 'Save khi de trong Initial Balance -> bao required', {
        openGiftCards(); openAddGiftCard()
        h.clickHeaderBtn('^\\s*Save\\s*$', 6)
        h.expectText('New Gift Card', 6)
        MahoHelper.check(h.isBlocked('required'), 'Khong bao loi required')
    })

    h.runTC('TC22', 'Recipient Email sai dinh dang -> bao loi', {
        openGiftCards(); openAddGiftCard()
        h.selectFirstNonEmpty(websiteSelect())
        h.fillEl(balanceInput(), '10')
        h.fillEl(recipientEmailInput(), 'khong-phai-email')
        h.clickHeaderBtn('^\\s*Save\\s*$', 6)
        h.expectText('New Gift Card', 6)
        MahoHelper.check(h.isBlocked('valid email'), 'Khong bao loi valid email')
    })

    h.runTC('TC23', 'Initial Balance khong phai so -> bao loi', {
        openGiftCards(); openAddGiftCard()
        h.selectFirstNonEmpty(websiteSelect())
        h.fillEl(balanceInput(), 'abc')
        h.clickHeaderBtn('^\\s*Save\\s*$', 6)
        h.expectText('New Gift Card', 6)
        MahoHelper.check(h.isBlocked('Please enter a valid number in this field'), 'Khong bao loi valid number')
    })

    h.runTC('TC24', 'Tao gift card thanh cong va hien thi trong grid', {
        openGiftCards()
        String email = uniqueEmail()
        createGiftCard(email, [balance: '50'])
        findByEmail(email)
        MahoHelper.check(gridRows()[0].getText().contains('50'), 'So du 50 khong hien thi trong grid')
    })

    h.runTC('TC25', 'Save and Continue o lai trang edit', {
        openGiftCards()
        createGiftCard(uniqueEmail('qa.continue'), [continueEditing: true])
        MahoHelper.check(drv().getCurrentUrl().contains('edit'), 'Khong o lai trang edit')
        h.mustHeaderBtn('Back', 6)
    })

    h.runTC('TC26', 'Tao gift card voi du thong tin va ngay het han', {
        openGiftCards()
        String email = uniqueEmail('qa.full')
        createGiftCard(email, [
            balance      : '100',
            recipientName: 'QA Recipient',
            senderName   : 'QA Sender',
            senderEmail  : uniqueEmail('qa.sender'),
            message      : 'Chuc mung',
            comment      : 'Tao tu dong',
            expires      : '2030-12-31'
        ])
        findByEmail(email)
        MahoHelper.check(gridRows()[0].getText().contains('2030'), 'Ngay het han 2030 khong hien thi trong grid')
    })

    h.runTC('TC27', 'Click Edit mo trang chinh sua gift card', {
        openGiftCards()
        String email = uniqueEmail('qa.open')
        createGiftCard(email)
        findByEmail(email)
        openEditFirstRow()
    })

    h.runTC('TC28', 'Form Edit hien thi dung du lieu da tao', {
        openGiftCards()
        String email = uniqueEmail('qa.prefill')
        createGiftCard(email, [recipientName: 'QA Prefill'])
        findByEmail(email)
        openEditFirstRow()
        MahoHelper.check(recipientEmailInput().getAttribute('value') == email, 'Recipient Email khong khop')
        MahoHelper.check(recipientNameInput().getAttribute('value') == 'QA Prefill', 'Recipient Name khong khop')
    })

    h.runTC('TC29', 'Form Edit co du nut Back, Reset, Save', {
        openGiftCards()
        String email = uniqueEmail('qa.buttons')
        createGiftCard(email)
        findByEmail(email)
        openEditFirstRow()
        for (String b : ['Back', 'Reset', 'Save']) {
            h.mustHeaderBtn(b, 6)
        }
    })

    h.runTC('TC30', 'Sua Recipient Name va luu thanh cong', {
        openGiftCards()
        String email = uniqueEmail('qa.edit')
        createGiftCard(email, [recipientName: 'Ten cu'])
        findByEmail(email)
        openEditFirstRow()
        h.fillEl(recipientNameInput(), 'Ten moi')
        h.clickHeaderBtn('^\\s*Save\\s*$', 8)
        h.expectText('(has been|was) (saved|created)', 15)
        findByEmail(email)
        openEditFirstRow()
        MahoHelper.check(recipientNameInput().getAttribute('value') == 'Ten moi', 'Ten moi khong duoc luu')
    })
} finally {
    h.closeBrowserSafe()
    h.finishReport(true)
}

