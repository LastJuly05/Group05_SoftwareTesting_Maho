import maho.MahoHelper
import org.openqa.selenium.*

import java.util.regex.Pattern

/**
 * 23130141 - Nguyen Tuan Kha - ASM8 (Part 1)
 * Module: Admin & Customers > Manage Customers (ADM-01, CUS-01 .. CUS-14) = 15 TCs
 */
MahoHelper h = new MahoHelper('23130141_Kha_Customers')
def drv = { h.drv() }

String WEBSITE = 'Maho Store'
List<String> createdEmails = []

def newCustomerData = { ->
    String u = MahoHelper.uid()
    return [first: "QA${u}", last: 'Tester', email: "qa.${u}@example.com", password: 'Qa@12345678']
}

def openCustomers = {
    h.goToMenu('Customers', 'Manage Customers')
    h.resetFilterIfPresent()
    h.expectText('Manage Customers', 10)
}

def gridRowsWithText = { String text ->
    return h.gridDataRows('table.data').findAll { it.getText().contains(text) }
}

def openNewCustomer = {
    openCustomers()
    h.clickHeaderBtn('^\\s*Add\\s*$', 8)
    h.expectText('New Customer', 10)
    h.selectByLabel(h.fieldByLabel('^Associate to Website$'), WEBSITE)
}

def fillCustomer = { Map d, String pwLabel = 'Password' ->
    if (d.first != null) h.fillEl(h.fieldByLabel('^First Name$'), d.first as String)
    if (d.last != null) h.fillEl(h.fieldByLabel('^Last Name$'), d.last as String)
    if (d.email != null) h.fillEl(h.fieldByLabel('^Email$'), d.email as String)
    if (d.password != null) h.fillEl(h.fieldByLabel("^${pwLabel}\$"), d.password as String)
}

def createCustomer = { Map overrides = [:] ->
    Map data = newCustomerData() + overrides
    openNewCustomer()
    fillCustomer(data)
    h.clickHeaderBtn('^\\s*Save(?! As)', 8)
    h.expectSaved(15)
    createdEmails << (data.email as String)
    return data
}

def showAccountTab = {
    try {
        h.fieldByLabel('^First Name$', 3)
    } catch (Throwable ignored) {
        h.openTab('Account Information')
        h.fieldByLabel('^First Name$', 8)
    }
}

def openCustomerEdit = { String email ->
    openCustomers()
    h.filterGridByColName('email', email)
    List<WebElement> rows = gridRowsWithText(email)
    MahoHelper.check(!rows.isEmpty(), "Khong tim thay customer ${email} trong danh sach")
    WebElement td = rows[0].findElements(By.tagName('td')).find { it.getText().contains(email) }
    h.clickEl(td)
    showAccountTab()
}

def deleteCustomer = { String email ->
    openCustomers()
    h.filterGridByColName('email', email)
    List<WebElement> rows = gridRowsWithText(email)
    if (rows.isEmpty()) {
        createdEmails.removeAll { it == email }
        return
    }
    WebElement td = rows[0].findElements(By.tagName('td')).find { it.getText().contains(email) }
    h.clickEl(td)
    showAccountTab()
    h.confirmAction({ h.clickHeaderBtn('^\\s*Delete', 6) }, true)
    h.expectDeleted(15)
    createdEmails.removeAll { it == email }
}

h.openAndLogin()
try {
    h.runTC('ADM-01', 'Dang nhap admin va hien thi menu chinh', {
        h.ensureLoggedIn()
        for (String item : ['Dashboard', 'Customers', 'Promotions']) {
            h.expectText(Pattern.quote(item), 8)
        }
    })

    h.runTC('CUS-01', 'Hien thi danh sach Manage Customers', {
        openCustomers()
        h.mustHeaderBtn('^\\s*Add\\s*$', 6)
        List<String> hdrs = h.gridHeaders('table.data').collect { it.toLowerCase() }
        for (String col : ['id', 'name', 'email', 'group']) {
            MahoHelper.check(hdrs.any { it.trim() == col }, "Thieu cot ${col}")
        }
        h.expectText('\\d+\\s+items', 6)
    })

    h.runTC('CUS-02', 'Tim kiem customer theo email', {
        Map data = createCustomer()
        openCustomers()
        h.filterGridByColName('email', data.email)
        MahoHelper.check(gridRowsWithText(data.email).size() == 1, 'Tim theo email khong ra dung 1 ket qua')
    })

    h.runTC('CUS-03', 'Them customer hop le', {
        Map data = createCustomer()
        openCustomers()
        h.filterGridByColName('email', data.email)
        List<WebElement> rows = gridRowsWithText(data.email)
        MahoHelper.check(rows.size() == 1, 'Customer moi tao khong xuat hien trong danh sach')
        MahoHelper.check(rows[0].getText().contains(data.first), 'Ten customer trong danh sach khong dung')
    })

    [['CUS-04', 'first', 'First Name'],
     ['CUS-05', 'last', 'Last Name'],
     ['CUS-06', 'email', 'Email'],
     ['CUS-07', 'password', 'Password']].each { List item ->
        String tcId = item[0]
        String key = item[1]
        String lbl = item[2]
        h.runTC(tcId, "Bo trong truong bat buoc: ${lbl}", {
            Map data = newCustomerData()
            data[key] = ''
            openNewCustomer()
            fillCustomer(data)
            h.clickHeaderBtn('^\\s*Save(?! As)', 6)
            MahoHelper.check(h.isBlocked('required|valid|characters|already|exist|select|date'), "Khong chan khi bo trong ${lbl}")
            h.expectText('New Customer', 6)
        })
    }

    h.runTC('CUS-08', 'Email sai dinh dang', {
        Map data = newCustomerData() + [email: 'abc']
        openNewCustomer()
        fillCustomer(data)
        h.clickHeaderBtn('^\\s*Save(?! As)', 6)
        MahoHelper.check(h.isBlocked('valid email'), 'Khong bao loi khi email sai dinh dang')
    })

    h.runTC('CUS-09', 'Email da ton tai', {
        Map old = createCustomer()
        Map dup = newCustomerData() + [email: old.email]
        openNewCustomer()
        fillCustomer(dup)
        h.clickHeaderBtn('^\\s*Save(?! As)', 6)
        MahoHelper.check(h.isBlocked('already|exist'), 'Khong bao loi khi email da ton tai')
        openCustomers()
        h.filterGridByColName('email', old.email)
        MahoHelper.check(gridRowsWithText(old.email).size() == 1, 'Co 2 customer cung email')
    })

    h.runTC('CUS-10', 'Mat khau qua ngan (< 7 ky tu)', {
        Map data = newCustomerData() + [password: '123']
        openNewCustomer()
        fillCustomer(data)
        h.clickHeaderBtn('^\\s*Save(?! As)', 6)
        MahoHelper.check(h.isBlocked('7 or more|at least 7|characters'), 'Khong bao loi khi mat khau duoi 7 ky tu')
    })

    h.runTC('CUS-11', 'Sua First Name cua customer', {
        Map data = createCustomer()
        String newFirst = data.first + 'Edit'
        openCustomerEdit(data.email)
        h.fillEl(h.fieldByLabel('^First Name$'), newFirst)
        h.clickHeaderBtn('^\\s*Save(?! As)', 8)
        h.expectSaved(15)
        openCustomers()
        h.filterGridByColName('email', data.email)
        MahoHelper.check(gridRowsWithText(data.email)[0].getText().contains(newFirst), 'Ten moi khong duoc luu')
    })

    h.runTC('CUS-12', 'Sua nhung bo trong First Name', {
        Map data = createCustomer()
        openCustomerEdit(data.email)
        h.fillEl(h.fieldByLabel('^First Name$'), '')
        h.clickHeaderBtn('^\\s*Save(?! As)', 6)
        MahoHelper.check(h.isBlocked('required'), 'Khong bao loi khi xoa trong First Name')
        openCustomers()
        h.filterGridByColName('email', data.email)
        MahoHelper.check(gridRowsWithText(data.email)[0].getText().contains(data.first), 'Du lieu cu khong duoc giu nguyen')
    })

    h.runTC('CUS-13', 'Sua email trung customer khac', {
        Map first = createCustomer()
        Map second = createCustomer()
        openCustomerEdit(second.email)
        h.fillEl(h.fieldByLabel('^Email$'), first.email)
        h.clickHeaderBtn('^\\s*Save(?! As)', 6)
        MahoHelper.check(h.isBlocked('already|exist'), 'Khong bao loi khi doi sang email da ton tai')
    })

    h.runTC('CUS-14', 'Xoa customer', {
        Map data = createCustomer()
        deleteCustomer(data.email)
        openCustomers()
        h.filterGridByColName('email', data.email)
        MahoHelper.check(gridRowsWithText(data.email).isEmpty(), 'Customer da xoa nhung van con trong danh sach')
    })
} finally {
    for (String email : createdEmails.unique()) {
        try { deleteCustomer(email) } catch (Throwable ignored) { }
    }
    h.closeBrowserSafe()
    h.finishReport(true)
}

