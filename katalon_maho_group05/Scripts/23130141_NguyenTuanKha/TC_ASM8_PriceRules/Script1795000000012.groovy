import maho.MahoHelper
import org.openqa.selenium.*
import org.openqa.selenium.support.ui.Select

/**
 * 23130141 - Nguyen Tuan Kha - ASM8 (Part 2)
 * Modules: Promotions > Catalog Price Rules (CPR: 13 TCs) & Shopping Cart Price Rules (SCR: 15 TCs) = 28 TCs
 */
MahoHelper h = new MahoHelper('23130141_Kha_PriceRules')
def drv = { h.drv() }

String WEBSITE = 'Maho Store'
List<String> GROUPS = ['NOT LOGGED IN', 'General']
String CPR = 'Catalog Price Rules'
String SCR = 'Shopping Cart Price Rules'
List<List<String>> createdRules = [] // [kind, name]

def newName = { String prefix -> "QA ${prefix} ${MahoHelper.uid()}" }

def openRules = { String kind ->
    h.goToMenu('Promotions', kind)
    h.resetFilterIfPresent()
    h.expectText("^${kind}\$", 10)
}

def openNewRule = { String kind ->
    openRules(kind)
    h.clickHeaderBtn('^\\s*Add\\s*$', 8)
    h.expectText('New Rule', 10)
}

def fillRuleInfo = { Map o ->
    if (o.containsKey('name')) h.fillEl(h.fieldByLabel('^Rule Name$'), o.name as String)
    if (o.status) h.selectByLabel(h.fieldByLabel('^Status$'), o.status as String)

    List<String> websites = o.containsKey('websites') ? (o.websites as List<String>) : [WEBSITE]
    WebElement wSel = h.fieldByLabel('^Websites$')
    if (websites.isEmpty()) {
        new Select(wSel).deselectAll()
    } else {
        h.selectMultipleByLabels(wSel, websites)
    }

    List<String> groups = o.containsKey('groups') ? (o.groups as List<String>) : GROUPS
    WebElement gSel = h.fieldByLabel('^Customer Groups$')
    if (groups.isEmpty()) {
        new Select(gSel).deselectAll()
    } else {
        h.selectMultipleByLabels(gSel, groups)
    }

    if (o.coupon_code != null) {
        h.selectByLabel(h.fieldByLabel('^Coupon$'), 'Specific Coupon')
        h.fillEl(h.fieldByLabel('^Coupon Code$'), o.coupon_code as String)
    }
    if (o.from_date) h.fillEl(h.fieldByLabel('^From Date$'), o.from_date as String)
    if (o.to_date) h.fillEl(h.fieldByLabel('^To Date$'), o.to_date as String)
}

def fillDiscount = { String amount ->
    h.openTab('Actions')
    h.fillEl(h.fieldByLabel('^Discount Amount$'), amount)
}

def createRule = { String kind, Map overrides = [:] ->
    Map o = [name: newName('Rule'), discount: '10'] + overrides
    openNewRule(kind)
    fillRuleInfo(o)
    fillDiscount(o.discount as String)
    h.clickHeaderBtn('^\\s*Save(?! As)', 8)
    h.expectSaved(15)
    createdRules << [kind, o.name as String]
    return o.name as String
}

def gridRowsWithText = { String text ->
    return h.gridDataRows('table.data').findAll { it.getText().contains(text) }
}

def openRuleEdit = { String kind, String name ->
    openRules(kind)
    h.filterGridByColName('name', name)
    List<WebElement> rows = gridRowsWithText(name)
    MahoHelper.check(!rows.isEmpty(), "Khong tim thay rule '${name}' trong danh sach")
    WebElement td = rows[0].findElements(By.tagName('td')).find { it.getText().contains(name) }
    h.clickEl(td)
    h.fieldByLabel('^Rule Name$', 10)
}

def deleteRule = { String kind, String name ->
    openRules(kind)
    h.filterGridByColName('name', name)
    List<WebElement> rows = gridRowsWithText(name)
    if (rows.isEmpty()) {
        createdRules.removeAll { it[0] == kind && it[1] == name }
        return
    }
    WebElement td = rows[0].findElements(By.tagName('td')).find { it.getText().contains(name) }
    h.clickEl(td)
    h.fieldByLabel('^Rule Name$', 10)
    h.confirmAction({ h.clickHeaderBtn('^\\s*Delete', 6) }, true)
    h.expectDeleted(15)
    createdRules.removeAll { it[0] == kind && it[1] == name }
}

h.openAndLogin()
try {
    [[CPR, 'CPR'], [SCR, 'SCR']].each { List pair ->
        String kind = pair[0]
        String tag = pair[1]

        h.runTC("${tag}-RULE-01", "${kind}: Hien thi danh sach", {
            openRules(kind)
            h.mustHeaderBtn('^\\s*Add\\s*$', 6)
            List<String> hdrs = h.gridHeaders('table.data').collect { it.toLowerCase() }
            MahoHelper.check(hdrs.any { it.contains('rule name') || it.trim() == 'name' }, 'Thieu cot Rule Name')
            MahoHelper.check(hdrs.any { it.trim() == 'status' }, 'Thieu cot Status')
        })

        h.runTC("${tag}-RULE-02", "${kind}: Them rule hop le", {
            String name = createRule(kind)
            openRules(kind)
            h.filterGridByColName('name', name)
            MahoHelper.check(gridRowsWithText(name).size() == 1, 'Rule moi tao khong xuat hien trong danh sach')
        })

        h.runTC("${tag}-RULE-03", "${kind}: Bo trong Rule Name", {
            openNewRule(kind)
            fillRuleInfo([name: ''])
            fillDiscount('10')
            h.clickHeaderBtn('^\\s*Save(?! As)', 6)
            MahoHelper.check(h.isBlocked('required', ['Rule Information']), 'Khong bao loi khi bo trong Rule Name')
        })

        h.runTC("${tag}-RULE-04", "${kind}: Khong chon Website", {
            openNewRule(kind)
            fillRuleInfo([name: newName('NoSite'), websites: []])
            fillDiscount('10')
            h.clickHeaderBtn('^\\s*Save(?! As)', 6)
            MahoHelper.check(h.isBlocked('required|select', ['Rule Information']), 'Khong bao loi khi khong chon Websites')
        })

        h.runTC("${tag}-RULE-05", "${kind}: Khong chon Customer Group", {
            openNewRule(kind)
            fillRuleInfo([name: newName('NoGroup'), groups: []])
            fillDiscount('10')
            h.clickHeaderBtn('^\\s*Save(?! As)', 6)
            MahoHelper.check(h.isBlocked('required|select', ['Rule Information']), 'Khong bao loi khi khong chon Customer Groups')
        })

        h.runTC("${tag}-RULE-06", "${kind}: Bo trong Discount Amount", {
            openNewRule(kind)
            fillRuleInfo([name: newName('NoDiscount')])
            fillDiscount('')
            h.clickHeaderBtn('^\\s*Save(?! As)', 6)
            MahoHelper.check(h.isBlocked('required'), 'Khong bao loi khi bo trong Discount Amount')
        })

        h.runTC("${tag}-RULE-07", "${kind}: Discount Amount khong phai so", {
            openNewRule(kind)
            fillRuleInfo([name: newName('BadDiscount')])
            fillDiscount('abc')
            h.clickHeaderBtn('^\\s*Save(?! As)', 6)
            MahoHelper.check(h.isBlocked('valid number|number'), 'Khong bao loi khi Discount Amount la chu')
        })

        h.runTC("${tag}-RULE-08", "${kind}: Ngay ket thuc truoc ngay bat dau", {
            openNewRule(kind)
            fillRuleInfo([name: newName('BadDate'), from_date: '2026-12-31', to_date: '2026-01-01'])
            fillDiscount('10')
            h.clickHeaderBtn('^\\s*Save(?! As)', 6)
            MahoHelper.check(h.isBlocked('date'), 'Cho phep luu khi To Date som hon From Date')
        })

        h.runTC("${tag}-RULE-09", "${kind}: Tim kiem theo ten", {
            String name = createRule(kind)
            openRules(kind)
            h.filterGridByColName('name', name)
            MahoHelper.check(gridRowsWithText(name).size() == 1, 'Tim theo ten khong ra dung 1 ket qua')
        })

        h.runTC("${tag}-RULE-10", "${kind}: Sua ten rule", {
            String name = createRule(kind)
            String newN = name + ' Edit'
            createdRules << [kind, newN]
            openRuleEdit(kind, name)
            h.fillEl(h.fieldByLabel('^Rule Name$'), newN)
            h.clickHeaderBtn('^\\s*Save(?! As)', 8)
            h.expectSaved(15)
            openRules(kind)
            h.filterGridByColName('name', newN)
            MahoHelper.check(gridRowsWithText(newN).size() == 1, 'Ten moi khong duoc luu')
        })

        h.runTC("${tag}-RULE-11", "${kind}: Sua Discount Amount", {
            String name = createRule(kind, [discount: '10'])
            openRuleEdit(kind, name)
            fillDiscount('25')
            h.clickHeaderBtn('^\\s*Save(?! As)', 8)
            h.expectSaved(15)
            openRuleEdit(kind, name)
            h.openTab('Actions')
            String val = (h.fieldByLabel('^Discount Amount$').getAttribute('value') ?: '').trim()
            MahoHelper.check(val in ['25', '25.0000', '25.00'], "Discount Amount moi khong duoc luu: ${val}")
        })

        h.runTC("${tag}-RULE-12", "${kind}: Doi trang thai Active/Inactive", {
            String name = createRule(kind)
            openRuleEdit(kind, name)
            WebElement st = h.fieldByLabel('^Status$')
            String before = new Select(st).getFirstSelectedOption().getText().trim()
            String after = (before == 'Inactive') ? 'Active' : 'Inactive'
            h.selectByLabel(st, after)
            h.clickHeaderBtn('^\\s*Save(?! As)', 8)
            h.expectSaved(15)
            openRules(kind)
            h.filterGridByColName('name', name)
            String rowTxt = gridRowsWithText(name)[0].getText()
            MahoHelper.check((rowTxt =~ /\b${after}\b/).find(), "Trang thai khong doi tu ${before} sang ${after}")
        })

        h.runTC("${tag}-RULE-13", "${kind}: Xoa rule", {
            String name = createRule(kind)
            deleteRule(kind, name)
            openRules(kind)
            h.filterGridByColName('name', name)
            MahoHelper.check(gridRowsWithText(name).isEmpty(), 'Rule da xoa nhung van con trong danh sach')
        })
    }

    h.runTC('SCR-RULE-14', "${SCR}: Tao rule voi Coupon Code", {
        String code = "QA${MahoHelper.uid()}"
        String name = createRule(SCR, [coupon_code: code])
        openRules(SCR)
        h.filterGridByColName('name', name)
        MahoHelper.check(gridRowsWithText(name)[0].getText().contains(code), 'Coupon code khong hien thi trong danh sach')
    })

    h.runTC('SCR-RULE-15', "${SCR}: Coupon Code trung -> bao loi", {
        String code = "QA${MahoHelper.uid()}"
        createRule(SCR, [coupon_code: code])
        openNewRule(SCR)
        fillRuleInfo([name: newName('DupCoupon'), coupon_code: code])
        fillDiscount('10')
        h.clickHeaderBtn('^\\s*Save(?! As)', 6)
        MahoHelper.check(h.isBlocked('already|exist|unique|duplicate'), 'Cho phep 2 rule cung coupon code')
    })
} finally {
    for (List<String> pair : createdRules.unique()) {
        try { deleteRule(pair[0], pair[1]) } catch (Throwable ignored) { }
    }
    h.closeBrowserSafe()
    h.finishReport(true)
}

