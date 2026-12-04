import com.kms.katalon.core.util.KeywordUtil
import com.kms.katalon.core.webui.driver.DriverFactory
import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI
import maho.MahoHelper
import org.openqa.selenium.*
import org.openqa.selenium.support.ui.Select

/**
 * 23130270 - Luong Hoai Sang - ASM9 (Defect Probes)
 * Static Blocks (DSB_01..11), Widgets (DWG_01..12), Media Library (DML_01) = 24 defect probes
 */
MahoHelper h = new MahoHelper('23130270_Sang_ASM9')
String SV = '23130270'
double K = 0.3
def nap = { long ms -> Thread.sleep((long) (ms * K)) }
int PAUSE = 800
String RUN = new Date().format('HHmmss')
String EVID = h.evidenceDir

def drv = { DriverFactory.getWebDriver() }
def exe = { String s, Object a ->
    JavascriptExecutor je = (JavascriptExecutor) drv()
    return (a == null) ? je.executeScript(s) : je.executeScript(s, a)
}
def shot = { String n -> h.screenshot(n) }

def find = { String x, int sec ->
    long end = System.currentTimeMillis() + sec * 1000L
    while (true) {
        try { for (WebElement e : drv().findElements(By.xpath(x))) { if (e.isDisplayed()) { return e } } } catch (Throwable ignored) { }
        if (System.currentTimeMillis() > end) { return null }
        Thread.sleep(60)
    }
}
def must = { String x, String what, int sec = 6 ->
    WebElement e = find(x, sec)
    if (e == null) { throw new AssertionError('Khong tim thay: ' + what) }
    return e
}
def hl = { WebElement e ->
    try { exe("arguments[0].scrollIntoView({block:'center'});arguments[0].style.outline='3px solid red';", e) } catch (Throwable ignored) { }
}
def click = { WebElement e ->
    hl(e); nap(200)
    try { e.click() } catch (Throwable ignored) { exe('arguments[0].click();', e) }
    if (!h.inConfirm) { h.waitIdle(4000) }
}
def btnXp = { String t -> ("//button[normalize-space(.)='" + t + "'] | //a[normalize-space(.)='" + t + "'] | //*[@role='button' and normalize-space(.)='" + t + "'] | //input[@type='button' and @value='" + t + "']").toString() }
def btn = { String t -> click(must(btnXp(t), 'Nut ' + t)) }
def btnPresent = { String t, int s -> return find(btnXp(t), s) != null }

def fieldXp = { List labels, String idFb ->
    String c = labels.collect { "contains(normalize-space(.),'" + it + "')" }.join(' or ')
    String x = "//*[@id=//label[" + c + "]/@for]"
    if (idFb) { x += " | //*[@id='" + idFb + "']" }
    return x
}
def typeIn = { List labels, String idFb, String v ->
    WebElement e = must(fieldXp(labels, idFb), 'O nhap "' + labels[0] + '"')
    hl(e); e.clear()
    if (v) {
        if (v.length() > 300) { exe("arguments[0].value=arguments[1];", e, v) }
        else { e.sendKeys(v) }
    }
    nap(PAUSE)
}
def sel = { List labels, String idFb, String text ->
    WebElement e = must(fieldXp(labels, idFb), 'O chon "' + labels[0] + '"')
    hl(e)
    Select s = new Select(e)
    def o = s.options.find { it.text.trim().toLowerCase().contains(text.toLowerCase()) }
    if (o == null) { throw new AssertionError('Khong co lua chon "' + text + '" o ' + labels[0]) }
    s.selectByVisibleText(o.text); nap(PAUSE)
}
def pickIdx = { List labels, String idFb, int idx ->
    WebElement e = find(fieldXp(labels, idFb), 2)
    if (e != null) { try { hl(e); new Select(e).selectByIndex(idx); nap(PAUSE) } catch (Throwable ignored) { } }
}
def setContent = { String id, String v ->
    try { exe("var e=document.getElementById('" + id + "'); if(e){e.value=arguments[0];}", v) } catch (Throwable ignored) { }
    nap(PAUSE)
}

def goGrid = { String sub ->
    h.goToMenu('CMS', sub)
    if (btnPresent('Reset Filter', 2)) { btn('Reset Filter'); h.waitIdle(4000) }
}
def goTab = { String n ->
    click(must("//ul[contains(@id,'tabs')]//a[contains(normalize-space(.),'" + n + "')] | //*[normalize-space(text())='" + n + "']", 'Tab ' + n))
}
def said  = { String p, int s = 8 -> return find("//*[text()[contains(.,'" + p + "')]]", s) != null }
def saved = { return said('has been saved') }
def blocked = {
    h.waitIdle(4000)
    boolean ok = find("//*[text()[contains(.,'has been saved')]]", 1) != null
    String low = "translate(.,'ABCDEFGHIJKLMNOPQRSTUVWXYZ','abcdefghijklmnopqrstuvwxyz')"
    String x = "//*[not(self::option) and not(self::script) and text()[contains(" + low + ",'required') or contains(" + low + ",'already') or contains(" + low + ",'exist') or contains(" + low + ",'valid') or contains(" + low + ",'at least') or contains(" + low + ",'error')]] | //*[contains(@class,'validation-advice') or contains(@class,'error-msg')]"
    boolean err = find(x, 2) != null
    boolean inv = false
    try { inv = exe("return document.querySelectorAll('input:invalid,select:invalid').length>0;", null) as boolean } catch (Throwable ignored) { }
    return (err || inv) && !ok
}
def filter = { String col, String v ->
    WebElement e = must("//input[@name='" + col + "']", 'O loc cot ' + col)
    hl(e); e.clear(); e.sendKeys(v); e.sendKeys(Keys.ENTER)
    h.waitIdle(5000)
}
def rowXp   = { String t -> ("//tr[td[contains(normalize-space(.),'" + t + "')]]").toString() }
def gridHas = { String t -> return find(rowXp(t), 4) != null }
def openRow = { String t -> click(must(rowXp(t) + "/td[contains(normalize-space(.),'" + t + "')]", 'Dong chua ' + t)); h.waitIdle(4000) }
def delItem = { String sub, String col, String t ->
    goGrid(sub); filter(col, t); openRow(t)
    h.confirmAction({ btn('Delete') }, true)
}

def SB_T = ['Title']; def SB_I = ['Identifier']; def SB_S = ['Status', 'Enable']
def WG_T = ['Widget Instance Title', 'Title']
def createWidget = { String t, String sort, boolean withStore ->
    goGrid('Widgets'); btn('Add')
    sel(['Type'], 'instance_code', 'Orders and Returns')
    pickIdx(['Design Package'], 'theme_id', 1)
    btn('Continue'); h.waitIdle(4000)
    goTab('Frontend Properties')
    typeIn(WG_T, 'title', t)
    if (withStore) { pickIdx(['Assign to Store Views', 'Store View'], 'store_ids', 0) }
    typeIn(['Sort Order'], 'sort_order', sort)
    btn('Save')
}

List obs = []
def pageMsg = {
    try { return String.valueOf(exe("var e=document.querySelector('.messages,.error-msg,.validation-advice,.notice-msg,.success-msg');return e?e.innerText:'';", null)).replaceAll('[\\r\\n,]', ' ') } catch (Throwable ignored) { return '' }
}
def outcome = {
    if (said('has been saved', 1)) { return 'SAVED' }
    if (blocked()) { return 'BLOCKED' }
    return 'OTHER'
}
def rec = { String id, String desc, String expect, String actual, String msg ->
    String v = (expect.tokenize('|').contains(actual)) ? 'AS_EXPECTED' : (actual == 'ERROR' ? 'CHECK_SCRIPT' : 'SUSPECT_DEFECT')
    obs << [id, desc, expect, actual, v, msg]
    KeywordUtil.logInfo('[' + v + '] ' + id + ' | expect=' + expect + ' actual=' + actual + ' | ' + desc + ' | ' + msg)
}
String lastAlert = ''
String P = 'ADV' + RUN + SV

def acceptAlert = { try { Alert a = drv().switchTo().alert(); lastAlert = a.getText(); a.accept(); return true } catch (Throwable ignored) { return false } }
def val = { String id -> try { return String.valueOf(exe("var e=document.getElementById(arguments[0]);return e?e.value:null;", id)) } catch (Throwable ignored) { return null } }
def rowCount = { String t -> try { return ((Number) exe("var t=arguments[0];return [].slice.call(document.querySelectorAll('tbody tr')).filter(function(r){return r.innerText.indexOf(t)>=0}).length;", t)).intValue() } catch (Throwable ignored) { return -1 } }
def countText = { String t -> try { return ((Number) exe("var t=arguments[0];return document.body.innerText.split(t).length-1;", t)).intValue() } catch (Throwable ignored) { return -1 } }
def errWords = { String s -> (s ?: '').toLowerCase().find(/error|invalid|not allowed|cannot|can't|failed|exist|already|illegal|forbidden|denied|required|wrong/) != null }
def toGrid = { String sub, String col, String t -> goGrid(sub); filter(col, t) }
def ti = { String id -> P + id }
def idf = { String id -> (id + RUN).toLowerCase() }

def T = { String id, String desc, String expect, Closure body ->
    h.currentTcId = id
    h.currentTcName = desc
    h.tcStartMs = System.currentTimeMillis()
    h.tcSteps = []
    h.tcStepFreq = [:]
    h.traceStep("PROBE: ${desc}")
    String actual = ''; String m = ''; String shotRel = ''
    try {
        def r = body()
        actual = (r instanceof CharSequence && r.toString()) ? r.toString() : outcome()
        m = pageMsg(); shotRel = shot(id)
    } catch (Throwable t) {
        actual = 'ERROR'
        m = String.valueOf(t.getMessage()).replaceAll('[\\r\\n,]', ' ')
        shotRel = shot(id + '_ERR')
    } finally {
        double sec = ((System.currentTimeMillis() - h.tcStartMs) / 1000.0).round(2)
        String v = (expect.tokenize('|').contains(actual)) ? 'AS_EXPECTED' : (actual == 'ERROR' ? 'CHECK_SCRIPT' : 'SUSPECT_DEFECT')
        h.recordCustomResult(id, desc, v, "expect=${expect}; actual=${actual}; msg=${m}", sec, v == 'CHECK_SCRIPT' ? shotRel : '')
        h.currentTcId = ''
        h.currentTcName = ''
    }
    rec(id, desc, expect, actual, m)
    h.ensureLoggedIn()
}
def sweep = { String sub, String col ->
    for (int i = 0; i < 80; i++) {
        try { goGrid(sub); filter(col, P); if (!gridHas(P)) { break }; delItem(sub, col, P) } catch (Throwable ignored) { break }
    }
}
def newBlockS = { String t, String ident, String status, String content ->
    goGrid('Static Blocks'); btn('Add')
    typeIn(SB_T, 'block_title', t); typeIn(SB_I, 'block_identifier', ident)
    pickIdx(['Store View'], 'block_stores', 0)
    sel(SB_S, 'block_is_active', status)
    setContent('block_content', content)
    btn('Save')
}
def openB = { String id -> toGrid('Static Blocks', 'title', ti(id)); openRow(ti(id)) }
def mkW = { String id, String sort -> createWidget(ti(id), sort, true) }
def openW = { String id -> toGrid('Widgets', 'title', ti(id)); openRow(ti(id)); goTab('Frontend Properties') }
def sortProbe = { String id, String sort ->
    createWidget(ti(id), sort, true)
    if (outcome() != 'SAVED') { return 'BLOCKED' }
    openW(id); return 'SAVED_input=' + sort + '_stored=' + val('sort_order')
}
def rawSubmit = {
    exe("var f=document.getElementById('edit_form')||document.querySelector('form[id*=edit]');HTMLFormElement.prototype.submit.call(f);return 1;", null)
    h.waitIdle(4000)
}
def newFolder = { String name ->
    goGrid('Media Library'); h.waitIdle(4000)
    WebElement b = must("//button[contains(normalize-space(.),'Create Folder')]", 'Nut Create Folder', 8)
    hl(b); nap(600)
    try { b.click() } catch (Throwable ignored) { }
    Thread.sleep(800)
    Alert a = drv().switchTo().alert()
    a.sendKeys(name); a.accept()
    Thread.sleep(2500); h.waitIdle(4000)
    acceptAlert()
}

h.openAndLogin()
try {
    // STATIC BLOCKS DEFECT PROBES (11)
    T('DSB_01', 'Title 256 ky tu van duoc luu (vuot gioi han 255)', 'BLOCKED', {
        newBlockS(ti('dsb01').padRight(256, 'L'), idf('dsb01'), 'Enabled', 'x')
        if (outcome() != 'SAVED') { return 'BLOCKED' }
        openB('dsb01'); 'SAVED_input_len=256_stored_len=' + val('block_title').length()
    })
    T('DSB_02', 'Identifier 256 ky tu van duoc luu (vuot gioi han 255)', 'BLOCKED', {
        newBlockS(ti('dsb02'), ('d7' + RUN).padRight(256, 'i'), 'Enabled', 'x')
        if (outcome() != 'SAVED') { return 'BLOCKED' }
        openB('dsb02'); 'SAVED_input_len=256_stored_len=' + val('block_identifier').length()
    })
    T('DSB_03', 'Title 5000 ky tu van duoc luu', 'BLOCKED', {
        newBlockS(ti('dsb03').padRight(5000, 'L'), idf('dsb03'), 'Enabled', 'x')
        if (outcome() != 'SAVED') { return 'BLOCKED' }
        openB('dsb03'); 'SAVED_input_len=5000_stored_len=' + val('block_title').length()
    })
    T('DSB_04', 'Identifier trung khac hoa/thuong van tao duoc 2 block', 'BLOCKED', {
        newBlockS(ti('dsb04a'), idf('dsb04'), 'Enabled', 'x'); newBlockS(ti('dsb04b'), idf('dsb04').toUpperCase(), 'Enabled', 'x')
        if (outcome() != 'SAVED') { return 'BLOCKED' }
        toGrid('Static Blocks', 'identifier', idf('dsb04')); 'DUPLICATE_CREATED(rows=' + rowCount(P) + ')'
    })
    T('DSB_05', 'Sua cung 1 block o 2 tab: tab cu ghi de tab moi (lost update)', 'BLOCKED|CONFLICT_WARNING', {
        newBlockS(ti('dsb05'), idf('dsb05'), 'Enabled', 'orig'); openB('dsb05')
        String url = drv().getCurrentUrl(); String h1 = drv().getWindowHandle()
        exe('window.open(arguments[0]);', url); nap(2500)
        String h2 = drv().getWindowHandles().find { it != h1 }
        drv().switchTo().window(h2); h.waitIdle(4000)
        setContent('block_content', 'from_tab2'); typeIn(SB_T, 'block_title', ti('dsb05') + '_t2'); btn('Save'); saved()
        drv().switchTo().window(h1)
        setContent('block_content', 'from_tab1'); btn('Save'); String s1 = outcome()
        toGrid('Static Blocks', 'title', ti('dsb05')); openRow(ti('dsb05'))
        s1 == 'SAVED' ? ('SILENT_OVERWRITE(tab2_title_lost; stored_title=' + val('block_title') + '; stored_content=' + val('block_content') + ')') : s1
    })
    T('DSB_06', 'Title co khoang trang dau/cuoi khong bi trim', 'TRIMMED|BLOCKED', {
        newBlockS('   ' + ti('dsb06') + '  ', idf('dsb06'), 'Enabled', 'x')
        if (outcome() != 'SAVED') { return 'BLOCKED' }
        openB('dsb06'); String v = val('block_title'); (v == v?.trim()) ? 'TRIMMED' : 'NOT_TRIMMED(stored=[' + v + '])'
    })
    T('DSB_07', 'Title chi gom ky tu zero-width (nhin nhu rong) van duoc luu', 'BLOCKED', {
        newBlockS('\u200B\u200B\u200B', idf('dsb07'), 'Enabled', 'x')
        outcome() == 'SAVED' ? 'SAVED_zero_width_title' : 'BLOCKED'
    })
    T('DSB_08', 'Bo qua validation client: Identifier rong van duoc luu', 'BLOCKED', {
        goGrid('Static Blocks'); btn('Add')
        typeIn(SB_T, 'block_title', ti('dsb08')); typeIn(SB_I, 'block_identifier', '')
        pickIdx(['Store View'], 'block_stores', 0); sel(SB_S, 'block_is_active', 'Enabled'); setContent('block_content', 'x')
        rawSubmit()
        outcome() == 'SAVED' ? 'SAVED_EMPTY_IDENTIFIER' : 'BLOCKED'
    })
    T('DSB_09', 'Bo qua validation client: Identifier chi gom khoang trang van duoc luu', 'BLOCKED', {
        goGrid('Static Blocks'); btn('Add')
        typeIn(SB_T, 'block_title', ti('dsb09')); typeIn(SB_I, 'block_identifier', '     ')
        pickIdx(['Store View'], 'block_stores', 0); sel(SB_S, 'block_is_active', 'Enabled'); setContent('block_content', 'x')
        rawSubmit()
        outcome() == 'SAVED' ? 'SAVED_BLANK_IDENTIFIER' : 'BLOCKED'
    })
    T('DSB_10', 'Bo qua validation client: khong chon Store View van luu duoc block', 'BLOCKED', {
        goGrid('Static Blocks'); btn('Add')
        typeIn(SB_T, 'block_title', ti('dsb10')); typeIn(SB_I, 'block_identifier', idf('dsb10'))
        sel(SB_S, 'block_is_active', 'Enabled'); setContent('block_content', 'x')
        exe("var s=document.getElementById('block_stores'); if(s){for(var i=0;i<s.options.length;i++){s.options[i].selected=false;}}", null)
        rawSubmit()
        outcome() == 'SAVED' ? 'SAVED_NO_STORE' : 'BLOCKED'
    })
    T('DSB_11', 'Bo qua validation client: Status = 99 (gia tri khong hop le) van duoc luu', 'BLOCKED', {
        goGrid('Static Blocks'); btn('Add')
        typeIn(SB_T, 'block_title', ti('dsb11')); typeIn(SB_I, 'block_identifier', idf('dsb11'))
        pickIdx(['Store View'], 'block_stores', 0); setContent('block_content', 'x')
        exe("var s=document.getElementById('block_is_active');var o=document.createElement('option');o.value='99';o.text='x99';s.appendChild(o);s.value='99';return 1;", null)
        rawSubmit()
        outcome() == 'SAVED' ? 'SAVED_INVALID_STATUS_99' : 'BLOCKED'
    })

    // WIDGETS DEFECT PROBES (12)
    T('DWG_01', 'Title 256 ky tu van duoc luu (vuot gioi han 255)', 'BLOCKED', {
        createWidget(ti('dwg01').padRight(256, 'L'), '1', true)
        if (outcome() != 'SAVED') { return 'BLOCKED' }
        openW('dwg01'); 'SAVED_input_len=256_stored_len=' + val('title').length()
    })
    T('DWG_02', 'Title 5000 ky tu van duoc luu', 'BLOCKED', {
        createWidget(ti('dwg02').padRight(5000, 'L'), '1', true)
        if (outcome() != 'SAVED') { return 'BLOCKED' }
        openW('dwg02'); 'SAVED_input_len=5000_stored_len=' + val('title').length()
    })
    T('DWG_03', 'Title co khoang trang dau/cuoi khong bi trim', 'TRIMMED|BLOCKED', {
        createWidget('   ' + ti('dwg03') + '  ', '1', true)
        if (outcome() != 'SAVED') { return 'BLOCKED' }
        openW('dwg03'); String v = val('title'); (v == v?.trim()) ? 'TRIMMED' : 'NOT_TRIMMED(stored=[' + v + '])'
    })
    T('DWG_04', 'Title chi gom ky tu zero-width (nhin nhu rong) van duoc luu', 'BLOCKED', {
        createWidget('\u200B\u200B\u200B', '1', true)
        outcome() == 'SAVED' ? 'SAVED_zero_width_title' : 'BLOCKED'
    })
    T('DWG_05', 'Sort Order = 99999999999999 (vuot INT) van duoc luu', 'BLOCKED', { sortProbe('dwg05', '99999999999999') })
    T('DWG_06', 'Sort Order = 2147483648 (max INT + 1) van duoc luu', 'BLOCKED', { sortProbe('dwg06', '2147483648') })
    T('DWG_07', 'Sort Order = 1.5 bi luu thanh 1', 'BLOCKED', { sortProbe('dwg07', '1.5') })
    T('DWG_08', 'Sort Order = 1e3 bi luu thanh 1000', 'BLOCKED', { sortProbe('dwg08', '1e3') })
    T('DWG_09', 'Sort Order = -5 van duoc luu', 'BLOCKED', { sortProbe('dwg09', '-5') })
    T('DWG_10', 'Khi sua: Sort Order = -9 van duoc luu', 'BLOCKED', {
        mkW('dwg10', '1'); openW('dwg10'); typeIn(['Sort Order'], 'sort_order', '-9'); btn('Save')
        if (outcome() != 'SAVED') { return 'BLOCKED' }
        openW('dwg10'); 'SAVED_input=-9_stored=' + val('sort_order')
    })
    T('DWG_11', 'Back sau khi Save roi Save lai tao ra widget trung', '1 row(s)', {
        mkW('dwg11', '1'); saved(); drv().navigate().back(); h.waitIdle(3000)
        if (btnPresent('Save', 2)) { btn('Save') }; acceptAlert()
        toGrid('Widgets', 'title', ti('dwg11')); rowCount(ti('dwg11')) + ' row(s)'
    })
    T('DWG_12', 'Sua cung widget o 2 tab: tab cu ghi de tab moi (lost update)', 'BLOCKED|CONFLICT_WARNING', {
        mkW('dwg12', '5'); openW('dwg12')
        String url = drv().getCurrentUrl(); String h1 = drv().getWindowHandle()
        exe('window.open(arguments[0]);', url); nap(2500)
        String h2 = drv().getWindowHandles().find { it != h1 }
        drv().switchTo().window(h2); h.waitIdle(4000); goTab('Frontend Properties')
        typeIn(WG_T, 'title', ti('dwg12') + '_t2'); btn('Save'); saved()
        drv().switchTo().window(h1)
        typeIn(['Sort Order'], 'sort_order', '11'); btn('Save'); String s1 = outcome()
        toGrid('Widgets', 'title', ti('dwg12')); openRow(ti('dwg12')); goTab('Frontend Properties')
        s1 == 'SAVED' ? ('SILENT_OVERWRITE(tab2_title_lost; stored_title=' + val('title') + '; sort=' + val('sort_order') + ')') : s1
    })

    // MEDIA LIBRARY DEFECT PROBE (1)
    T('DML_01', 'Ten thu muc trung khac hoa/thuong van tao duoc 2 thu muc', 'BLOCKED', {
        String n = 'at_c' + RUN
        newFolder(n); lastAlert = ''
        newFolder(n.toUpperCase())
        String msg = (lastAlert + ' ' + pageMsg())
        if (errWords(msg)) { return 'BLOCKED' }
        countText(n.toUpperCase()) > 0 ? 'CASE_DUPLICATE_CREATED' : 'BLOCKED'
    })

    sweep('Static Blocks', 'title')
    sweep('Widgets', 'title')
} finally {
    h.closeBrowserSafe()
    File csv2 = new File(EVID + '/ASM9_result_' + RUN + '.csv')
    csv2.setText('ID,Mo ta,Ky vong,Thuc te,Verdict,Thong bao cua web\n' + obs.collect { r -> r.collect { '"' + String.valueOf(it).replace('"', '""') + '"' }.join(',') }.join('\n'), 'UTF-8')
    int errCnt = obs.count { it[4] == 'CHECK_SCRIPT' } as int
    ['DSB', 'DWG', 'DML'].each { g ->
        List rows = obs.findAll { it[0].startsWith(g) }
        KeywordUtil.logInfo(g + ': tong ' + rows.size() + ' | SUSPECT ' + rows.count { it[4] == 'SUSPECT_DEFECT' } + ' | AS_EXPECTED ' + rows.count { it[4] == 'AS_EXPECTED' } + ' | CHECK_SCRIPT ' + rows.count { it[4] == 'CHECK_SCRIPT' })
    }
    KeywordUtil.logInfo('SUSPECT_DEFECT: ' + obs.findAll { it[4] == 'SUSPECT_DEFECT' }.collect { it[0] }.join(', '))
    KeywordUtil.logInfo('CSV: ' + csv2.absolutePath)
    h.finishReport(false)
    if (errCnt > 0) {
        KeywordUtil.markFailed("ASM9 co ${errCnt} probe loi script (CHECK_SCRIPT). Xem: ${csv2.absolutePath}")
    }
}

