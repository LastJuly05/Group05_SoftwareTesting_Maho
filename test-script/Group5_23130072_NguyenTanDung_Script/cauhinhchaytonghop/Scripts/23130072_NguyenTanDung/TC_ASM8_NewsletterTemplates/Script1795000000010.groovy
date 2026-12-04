import maho.MahoHelper
import org.openqa.selenium.*
import org.openqa.selenium.support.ui.Select

/**
 * 23130072 - Nguyen Tan Dung - ASM8
 * Module 3: Newsletter Templates (NSL-1 .. NSL-29) = 29 TCs
 */
MahoHelper h = new MahoHelper('23130072_Dung_NewsletterTemplates')
def drv = { h.drv() }

String TS = String.valueOf(System.currentTimeMillis())[-6..-1]
String N_SHARED = "Auto Template 01 ${TS}"

def gotoTemplates = {
    h.goToRoute('newsletter_template')
    h.mustHeaderBtn('^\\s*Add', 10)
}

def setContent = { String v ->
    WebElement t = h.mustAttached(By.cssSelector('[name="text"]'), 'Template content textarea', 8)
    if (!t.isDisplayed()) {
        WebElement tg = h.findBtn('show.*hide|hide.*show|source|html', null, 2)
        if (tg != null) {
            h.clickEl(tg)
            h.pause(400)
        }
    }
    if (t.isDisplayed()) {
        h.fillEl(t, v)
    } else {
        h.js("arguments[0].value = arguments[1]; arguments[0].dispatchEvent(new Event('change',{bubbles:true}));", t, v)
    }
}

def fillTpl = { Map o = [:] ->
    Map d = [
        code        : "Auto Template 02 ${TS}",
        subject     : 'Khuyen mai thang 11',
        sender_name : 'Maho Shop',
        sender_email: 'shop@example.com',
        text        : 'Xin chao quy khach, uu dai 10% cho don hang dau tien'
    ] + o
    for (String k : ['code', 'subject', 'sender_name', 'sender_email']) {
        h.fillEl(h.must(By.cssSelector("[name='${k}']"), k), d[k] as String)
    }
    setContent(d.text as String)
}

def openAddTpl = {
    gotoTemplates()
    h.clickHeaderBtn('^\\s*Add', 8)
    h.must(By.cssSelector('[name="code"]'), 'Template Name', 8)
}

def createTpl = { Map o = [:] ->
    openAddTpl()
    fillTpl(o)
    h.clickHeaderBtn('^\\s*Save(?! As)', 8)
    h.mustHeaderBtn('^\\s*Add', 10)
}

def tplSearch = { String header, String val ->
    gotoTemplates()
    h.resetFilterIfPresent()
    h.filterGridByHeader('table.data', header, val)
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

def openTpl = { String name ->
    tplSearch('Template Name', name)
    List<WebElement> cells = cellExact(name)
    MahoHelper.check(!cells.isEmpty(), "Khong tim thay template '${name}'")
    h.clickEl(cells[0])
    MahoHelper.check(h.must(By.cssSelector('[name="code"]'), 'code').getAttribute('value') == name, 'Template Name khong khop')
}

def expectTpl = { String name, boolean exists ->
    tplSearch('Template Name', name)
    int cnt = cellExact(name).size()
    MahoHelper.check(exists ? cnt >= 1 : cnt == 0, "Ky vong template '${name}' exists=${exists}, thuc te=${cnt}")
}

def cleanTemplates = {
    for (int k = 0; k < 40; k++) {
        tplSearch('Template Name', TS)
        List<WebElement> rows = h.gridDataRows('table.data')
        if (rows.isEmpty()) return
        h.clickEl(rows[0].findElements(By.tagName('td'))[1])
        h.must(By.cssSelector('[name="code"]'), 'code', 8)
        h.confirmAction({ h.clickHeaderBtn('^\\s*Delete', 6) }, true)
        h.expectDeleted(10)
    }
}

def invalidCase = { Map o, String errRegex ->
    openAddTpl()
    fillTpl(o)
    h.clickHeaderBtn('^\\s*Save(?! As)', 6)
    h.expectText(errRegex, 8)
    h.must(By.cssSelector('[name="code"]'), 'code', 5)
    MahoHelper.check(!h.hasSavedMessage(1), 'Khong duoc saved')
}

String REQ = 'This is a required field\\.'
String MAIL = 'valid email address'

h.openAndLogin()
try {
    createTpl([code: N_SHARED])

    h.runTC('NSL-1', 'Kiem tra hien thi trang danh sach Newsletter Templates', {
        gotoTemplates()
        List<String> hdrs = h.gridHeaders('table.data').collect { it.toLowerCase() }
        for (String k : ['id', 'template name', 'date added', 'date updated', 'subject', 'sender', 'template type', 'action']) {
            MahoHelper.check(hdrs.any { it.startsWith(k) }, "Thieu cot ${k}")
        }
    })

    h.runTC('NSL-2', 'Kiem tra hien thi form Add New Template', {
        openAddTpl()
        for (String f : ['code', 'subject', 'sender_name', 'sender_email', 'text', 'styles']) {
            h.mustAttached(By.cssSelector("[name='${f}']"), f, 6)
        }
        h.mustHeaderBtn('^\\s*Back', 6)
        h.mustHeaderBtn('^\\s*Reset\\s*$', 6)
        h.mustHeaderBtn('^\\s*Save', 6)
    })

    h.runTC('NSL-3', 'Them template voi du lieu hop le', {
        String n = "Auto Template 03 ${TS}"
        openAddTpl()
        fillTpl([code: n])
        h.clickHeaderBtn('^\\s*Save(?! As)', 8)
        h.mustHeaderBtn('^\\s*Add', 10)
        tplSearch('Template Name', n)
        String r = rowOf(n)[0].getText()
        MahoHelper.check(r.contains('Khuyen mai thang 11') && r.contains('Maho Shop'), 'Du lieu template moi khong khop')
    })

    h.runTC('NSL-4', 'Them template khi de trong Template Name', { invalidCase([code: ''], REQ) })
    h.runTC('NSL-5', 'Them template khi de trong Template Subject', { invalidCase([subject: ''], REQ) })
    h.runTC('NSL-6', 'Them template khi de trong Sender Name', { invalidCase([sender_name: ''], REQ) })
    h.runTC('NSL-7', 'Them template khi de trong Sender Email', { invalidCase([sender_email: ''], REQ) })
    h.runTC('NSL-8', 'Them template voi Sender Email sai dinh dang', { invalidCase([sender_email: 'abc'], MAIL) })
    h.runTC('NSL-9', 'Them template khi de trong Template Content', { invalidCase([text: ''], REQ) })

    h.runTC('NSL-10', 'Bam nut Back khi dang them template', {
        String n = "Auto Template Back ${TS}"
        openAddTpl()
        h.fillEl(h.must(By.cssSelector('[name="code"]'), 'code'), n)
        h.clickHeaderBtn('^\\s*Back', 6)
        h.mustHeaderBtn('^\\s*Add', 8)
        expectTpl(n, false)
    })

    h.runTC('NSL-11', 'Mo form sua template tu danh sach', {
        openTpl(N_SHARED)
        MahoHelper.check(h.must(By.cssSelector('[name="subject"]'), 'subject').getAttribute('value') == 'Khuyen mai thang 11', 'Subject khong khop')
        MahoHelper.check(h.must(By.cssSelector('[name="sender_name"]'), 'sender_name').getAttribute('value') == 'Maho Shop', 'Sender name khong khop')
        MahoHelper.check(h.must(By.cssSelector('[name="sender_email"]'), 'sender_email').getAttribute('value') == 'shop@example.com', 'Sender email khong khop')
        MahoHelper.check((h.mustAttached(By.cssSelector('[name="text"]'), 'text').getAttribute('value') ?: '').contains('Xin chao quy khach'), 'Text khong khop')
        h.mustHeaderBtn('^\\s*Delete', 6)
    })

    h.runTC('NSL-12', 'Sua Template Subject va luu', {
        String n = "Auto Template 12 ${TS}"
        createTpl([code: n])
        openTpl(n)
        h.fillEl(h.must(By.cssSelector('[name="subject"]'), 'subject'), 'Khuyen mai thang 12')
        h.clickHeaderBtn('^\\s*Save(?! As)', 8)
        h.mustHeaderBtn('^\\s*Add', 10)
        tplSearch('Template Name', n)
        MahoHelper.check(rowOf(n)[0].getText().contains('Khuyen mai thang 12'), 'Subject moi khong duoc luu')
    })

    h.runTC('NSL-13', 'Sua Template Name va Template Content', {
        String n = "Auto Template 13 ${TS}", e = "Auto Template 13 Edited ${TS}"
        createTpl([code: n])
        openTpl(n)
        h.fillEl(h.must(By.cssSelector('[name="code"]'), 'code'), e)
        setContent('Noi dung da sua')
        h.clickHeaderBtn('^\\s*Save(?! As)', 8)
        h.mustHeaderBtn('^\\s*Add', 10)
        expectTpl(e, true)
        openTpl(e)
        MahoHelper.check((h.mustAttached(By.cssSelector('[name="text"]'), 'text').getAttribute('value') ?: '').contains('Noi dung da sua'), 'Content moi khong luu')
    })

    h.runTC('NSL-14', 'Sua template nhung xoa trong Template Name', {
        openTpl(N_SHARED)
        h.fillEl(h.must(By.cssSelector('[name="code"]'), 'code'), '')
        h.clickHeaderBtn('^\\s*Save(?! As)', 6)
        h.expectText(REQ, 8)
        MahoHelper.check(!h.hasSavedMessage(1), 'Khong duoc saved')
        expectTpl(N_SHARED, true)
    })

    h.runTC('NSL-15', 'Xoa template - chon Cancel o hop xac nhan', {
        openTpl(N_SHARED)
        boolean seen = h.confirmAction({ h.clickHeaderBtn('^\\s*Delete', 6) }, false)
        MahoHelper.check(seen, 'Khong thay hop xac nhan')
        h.must(By.cssSelector('[name="code"]'), 'code', 6)
        expectTpl(N_SHARED, true)
    })

    h.runTC('NSL-16', 'Xoa template - xac nhan xoa', {
        String n = "Auto Template 16 ${TS}"
        createTpl([code: n])
        openTpl(n)
        boolean seen = h.confirmAction({ h.clickHeaderBtn('^\\s*Delete', 6) }, true)
        MahoHelper.check(seen, 'Khong thay hop xac nhan')
        h.expectText('The newsletter template has been deleted\\.', 10)
        expectTpl(n, false)
    })

    h.runTC('NSL-17', 'Loc danh sach theo ten template co ket qua', {
        tplSearch('Template Name', 'Auto Template')
        List<WebElement> rows = h.gridDataRows('table.data')
        MahoHelper.check(!rows.isEmpty() && rows.every { it.getText().toLowerCase().contains('auto template') }, 'Ket qua loc khong khop')
    })

    h.runTC('NSL-18', 'Loc danh sach voi tu khoa khong ton tai', {
        tplSearch('Template Name', 'xyzabc123')
        h.expectText('No records found\\.', 8)
    })

    h.runTC('NSL-19', 'Xem truoc (Preview) template', {
        tplSearch('Template Name', N_SHARED)
        WebElement row = rowOf(N_SHARED)[0]
        String mainHandle = drv().getWindowHandle()
        Set<String> before = drv().getWindowHandles()
        List<WebElement> selects = row.findElements(By.tagName('select'))
        if (!selects.isEmpty()) {
            h.selectByLabel(selects[0], 'Preview')
        } else {
            h.clickEl(row.findElement(By.xpath(".//*[contains(normalize-space(.),'Preview')]")))
        }
        h.pause(1500)
        Set<String> after = drv().getWindowHandles()
        String popHandle = after.find { !(it in before) } ?: mainHandle
        if (popHandle != mainHandle) drv().switchTo().window(popHandle)
        h.waitIdle(6000)
        boolean foundText = false
        long end = System.currentTimeMillis() + 15000L
        while (System.currentTimeMillis() < end && !foundText) {
            if (h.bodyText().contains('Xin chao quy khach')) { foundText = true; break }
            List<WebElement> frames = drv().findElements(By.tagName('iframe'))
            for (WebElement fr : frames) {
                try {
                    drv().switchTo().frame(fr)
                    if ((drv().findElement(By.tagName('body')).getText() ?: '').contains('Xin chao quy khach')) {
                        foundText = true
                        break
                    }
                } catch (Throwable ignored) {
                } finally {
                    drv().switchTo().window(popHandle)
                }
            }
            if (!foundText) Thread.sleep(400)
        }
        if (popHandle != mainHandle) {
            drv().close()
            drv().switchTo().window(mainHandle)
        }
        MahoHelper.check(foundText, 'Khong thay noi dung preview template')
    })

    h.runTC('NSL-20', 'Them template voi Sender Email thieu ten mien (shop@)', { invalidCase([sender_email: 'shop@'], MAIL) })
    h.runTC('NSL-21', 'Them template voi Sender Email chua 2 ky tu @', { invalidCase([sender_email: 'shop@@example.com'], MAIL) })

    h.runTC('NSL-22', 'Them template khi Template Name chi chua khoang trang', {
        openAddTpl()
        fillTpl([code: '     '])
        h.clickHeaderBtn('^\\s*Save(?! As)', 6)
        h.pause(1000)
        MahoHelper.check(!h.hasSavedMessage(1), 'Khong duoc saved')
        h.must(By.cssSelector('[name="code"]'), 'code', 5)
    })

    h.runTC('NSL-23', 'Them template voi Subject chua ky tu dac biet (& < > %)', {
        openAddTpl()
        fillTpl([code: "Auto Template Special ${TS}", subject: 'Giam 50% & uu dai <hot>'])
        h.clickHeaderBtn('^\\s*Save(?! As)', 8)
        h.waitIdle(5000)
        h.noFatalError()
    })

    h.runTC('NSL-24', 'Them template voi Template Content chua the HTML', {
        String n = "Auto Template Html ${TS}"
        createTpl([code: n, text: '<b>Xin chao</b> quy khach'])
        openTpl(n)
        MahoHelper.check((h.mustAttached(By.cssSelector('[name="text"]'), 'text').getAttribute('value') ?: '').contains('<b>Xin chao</b>'), 'HTML content khong duoc luu')
    })

    h.runTC('NSL-25', 'Nut Reset tren form them template', {
        openAddTpl()
        h.fillEl(h.must(By.cssSelector('[name="code"]'), 'code'), 'Auto Template Reset')
        h.fillEl(h.must(By.cssSelector('[name="subject"]'), 'subject'), 'Test reset')
        h.clickHeaderBtn('^\\s*Reset\\s*$', 6)
        h.waitIdle(4000)
        MahoHelper.check((h.must(By.cssSelector('[name="code"]'), 'code').getAttribute('value') ?: '') == '', 'Code khong rong')
        MahoHelper.check((h.must(By.cssSelector('[name="subject"]'), 'subject').getAttribute('value') ?: '') == '', 'Subject khong rong')
    })

    h.runTC('NSL-26', 'Sua Sender Email sang gia tri sai dinh dang', {
        openTpl(N_SHARED)
        h.fillEl(h.must(By.cssSelector('[name="sender_email"]'), 'sender_email'), 'abc')
        h.clickHeaderBtn('^\\s*Save(?! As)', 6)
        h.expectText(MAIL, 8)
        MahoHelper.check(!h.hasSavedMessage(1), 'Khong duoc saved')
        tplSearch('Template Name', N_SHARED)
        MahoHelper.check(rowOf(N_SHARED)[0].getText().contains('Maho Shop'), 'Du lieu goc bi thay doi')
    })

    h.runTC('NSL-27', 'Sua template roi bam Back (khong luu)', {
        openTpl(N_SHARED)
        h.fillEl(h.must(By.cssSelector('[name="subject"]'), 'subject'), 'Subject khong luu')
        h.clickHeaderBtn('^\\s*Back', 6)
        h.mustHeaderBtn('^\\s*Add', 8)
        tplSearch('Template Name', N_SHARED)
        MahoHelper.check(rowOf(N_SHARED)[0].getText().contains('Khuyen mai thang 11'), 'Subject bi thay doi khi bam Back')
    })

    h.runTC('NSL-28', 'Luu template khi khong thay doi du lieu', {
        openTpl(N_SHARED)
        h.clickHeaderBtn('^\\s*Save(?! As)', 8)
        h.mustHeaderBtn('^\\s*Add', 10)
        tplSearch('Template Name', N_SHARED)
        MahoHelper.check(rowOf(N_SHARED)[0].getText().contains('Khuyen mai thang 11'), 'Du lieu bi mat khi luu lai')
    })

    h.runTC('NSL-29', 'Loc danh sach theo Subject co ket qua', {
        tplSearch('Subject', 'Khuyen mai')
        List<WebElement> rows = h.gridDataRows('table.data')
        MahoHelper.check(!rows.isEmpty() && rows.every { it.getText().toLowerCase().contains('khuyen mai') }, 'Ket qua loc Subject khong khop')
    })
} finally {
    try { cleanTemplates() } catch (Throwable ignored) { }
    h.closeBrowserSafe()
    h.finishReport(true)
}

