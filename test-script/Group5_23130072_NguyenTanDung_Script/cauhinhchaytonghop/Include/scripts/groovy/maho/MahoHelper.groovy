package maho

import com.kms.katalon.core.configuration.RunConfiguration
import com.kms.katalon.core.util.KeywordUtil
import com.kms.katalon.core.webui.driver.DriverFactory
import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI
import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import internal.GlobalVariable
import org.openqa.selenium.*
import org.openqa.selenium.interactions.Actions
import org.openqa.selenium.support.ui.Select

import java.text.SimpleDateFormat
import java.util.regex.Pattern

/**
 * Shared Katalon + Selenium helper for Group 05 MahoCommerce Admin automation suite.
 * Includes:
 * - Fast native alert & modal handling (no 5s stall on confirm dialogs)
 * - Live lock file (Evidence/ACTIVE_RUN.lock) & progress log (Evidence/RUN_PROGRESS.log)
 * - Loop & slow-step detection + last-steps error trace
 * - Live auto-refreshing HTML dashboard (Evidence/LIVE_REPORT.html)
 */
class MahoHelper {
    String adminUrl
    String username
    String password
    int defaultTimeoutSec
    String suiteName
    String runId
    String rootEvidenceDir
    String evidenceDir
    String lastAlertText = ''
    List<List<String>> results = []

    // Live execution tracking
    boolean inConfirm = false
    String currentTcId = ''
    String currentTcName = ''
    String currentStep = 'INIT'
    long suiteStartMs = System.currentTimeMillis()
    long tcStartMs = System.currentTimeMillis()
    List<String> tcSteps = []
    Map<String, Integer> tcStepFreq = [:]
    List<String> warnings = []
    boolean ownSession = false

    MahoHelper(String suiteName = 'Group05') {
        this.suiteName = suiteName
        this.adminUrl = normalizeAdminUrl(safeGlobal('ADMIN_URL', 'https://demo.mahocommerce.com/admin2941834/').toString())
        this.username = safeGlobal('ADMIN_USER', 'demo').toString()
        this.password = safeGlobal('ADMIN_PASS', 'demo1234demo1234').toString()
        this.defaultTimeoutSec = (safeGlobal('TIMEOUT_SEC', 15) as Integer) ?: 15
        this.runId = new SimpleDateFormat('yyyyMMdd_HHmmss').format(new Date())
        String projDir = RunConfiguration.getProjectDir() ?: '.'
        this.rootEvidenceDir = "${projDir}/Evidence"
        new File(this.rootEvidenceDir).mkdirs()
        this.evidenceDir = "${this.rootEvidenceDir}/${suiteName}_${runId}"
        new File(this.evidenceDir).mkdirs()
        initLiveSessionIfNeeded()
    }

    // =========================================================================
    // SUITE SESSION LOCK & LIVE REPORTING
    // =========================================================================

    static void startSuiteSession(String masterSuiteName) {
        String projDir = RunConfiguration.getProjectDir() ?: '.'
        File root = new File("${projDir}/Evidence")
        root.mkdirs()
        String sid = new SimpleDateFormat('yyyyMMdd_HHmmss').format(new Date())
        Map session = [
            sessionId  : sid,
            suiteName  : masterSuiteName,
            startedAt  : nowStr(),
            startedMs  : System.currentTimeMillis(),
            status     : 'RUNNING',
            records    : [],
            warnings   : []
        ]
        writeJson(new File(root, 'SUITE_SESSION.json'), session)
        new File(root, 'RUN_PROGRESS.log').setText("[${nowStr()}] === BAT DAU TEST SUITE: ${masterSuiteName} ===\n", 'UTF-8')
        writeLock(root, [
            status     : 'RUNNING',
            suite      : masterSuiteName,
            module     : 'Starting...',
            tcId       : '-',
            tcName     : '-',
            currentStep: 'Khoi tao Test Suite',
            pass       : 0,
            fail       : 0,
            skip       : 0,
            totalDone  : 0,
            loopWarning: '',
            startedAt  : nowStr(),
            updatedAt  : nowStr(),
            elapsedSec : 0
        ])
        renderHtmlReport(root, session, readLock(root))
    }

    static void endSuiteSession(String masterSuiteName) {
        String projDir = RunConfiguration.getProjectDir() ?: '.'
        File root = new File("${projDir}/Evidence")
        if (!root.exists()) return
        File sessFile = new File(root, 'SUITE_SESSION.json')
        Map session = readJson(sessFile) ?: [suiteName: masterSuiteName, startedAt: nowStr(), startedMs: System.currentTimeMillis(), records: [], warnings: []]
        session.status = 'COMPLETED'
        session.finishedAt = nowStr()
        writeJson(sessFile, session)
        appendLog(root, "[${nowStr()}] === HOAN TAT TEST SUITE: ${masterSuiteName} ===")
        renderHtmlReport(root, session, [status: 'COMPLETED', suite: masterSuiteName, module: 'Done', tcId: '-', currentStep: 'Hoan tat', updatedAt: nowStr()])
        new File(root, 'ACTIVE_RUN.lock').delete()
    }

    private void initLiveSessionIfNeeded() {
        File root = new File(rootEvidenceDir)
        File sessFile = new File(root, 'SUITE_SESSION.json')
        Map sess = readJson(sessFile)
        if (sess != null && sess.status == 'RUNNING') {
            ownSession = false
        } else {
            ownSession = true
            Map session = [
                sessionId: runId,
                suiteName: suiteName,
                startedAt: nowStr(),
                startedMs: suiteStartMs,
                status   : 'RUNNING',
                records  : [],
                warnings : []
            ]
            writeJson(sessFile, session)
            new File(root, 'RUN_PROGRESS.log').setText("[${nowStr()}] === BAT DAU MODULE: ${suiteName} ===\n", 'UTF-8')
        }
        appendLog(root, "[${nowStr()}] >>> Module: ${suiteName}")
        updateLock('Khoi tao trinh duyet')
        refreshLiveHtml()
    }

    private static String nowStr() {
        return new SimpleDateFormat('HH:mm:ss').format(new Date())
    }

    private static Map readJson(File f) {
        try {
            if (f.exists() && f.length() > 0) {
                return (Map) new JsonSlurper().parse(f, 'UTF-8')
            }
        } catch (Throwable ignored) {
        }
        return null
    }

    private static void writeJson(File f, Object data) {
        try {
            f.setText(JsonOutput.prettyPrint(JsonOutput.toJson(data)), 'UTF-8')
        } catch (Throwable ignored) {
        }
    }

    private static void appendLog(File root, String line) {
        try {
            new File(root, 'RUN_PROGRESS.log').append(line + '\n', 'UTF-8')
        } catch (Throwable ignored) {
        }
    }

    private static Map readLock(File root) {
        return readJson(new File(root, 'ACTIVE_RUN.lock')) ?: [:]
    }

    private static void writeLock(File root, Map data) {
        writeJson(new File(root, 'ACTIVE_RUN.lock'), data)
    }

    void traceStep(String stepLabel, long stepDurationMs = -1L) {
        currentStep = stepLabel
        String cleanUrl = ''
        try {
            cleanUrl = (drv()?.getCurrentUrl() ?: '').replaceFirst('key/[^/]+/?', 'key/***/')
        } catch (Throwable ignored) {
        }
        String entry = stepDurationMs >= 0
            ? "${stepLabel} (${stepDurationMs}ms)"
            : stepLabel
        if (currentTcId) {
            tcSteps << "[${nowStr()}] ${entry}"
            if (tcSteps.size() > 25) tcSteps.remove(0)
        }

        // Loop / slow-step detection
        String freqKey = "${stepLabel}|${cleanUrl}"
        int count = (tcStepFreq[freqKey] ?: 0) + 1
        tcStepFreq[freqKey] = count

        File root = new File(rootEvidenceDir)
        String loopMsg = ''
        if (stepDurationMs > 6000L) {
            loopMsg = "CHAM (${stepDurationMs}ms): ${stepLabel}"
            warnings << "[${suiteName}][${currentTcId ?: '-'}] ${loopMsg}"
            appendLog(root, "[${nowStr()}] [SLOW] [${suiteName}] [${currentTcId ?: '-'}] ${loopMsg}")
        }
        if (count >= 5) {
            loopMsg = "NGHI NGO VONG LAP (${count} lan): ${stepLabel}"
            if (count == 5 || count == 10) {
                warnings << "[${suiteName}][${currentTcId ?: '-'}] ${loopMsg}"
                appendLog(root, "[${nowStr()}] [LOOP] [${suiteName}] [${currentTcId ?: '-'}] ${loopMsg}")
            }
            if (count >= 15) {
                throw new AssertionError("Phat hien vong lap vo han (${count} lan lap cung buoc): ${stepLabel}")
            }
        }
        if (tcSteps.size() >= 120) {
            throw new AssertionError("Vuot qua 120 buoc trong 1 test case (nghi ngo vong lap) tai: ${stepLabel}")
        }

        appendLog(root, "[${nowStr()}] [${suiteName}] [${currentTcId ?: '-'}] -> ${entry}")
        updateLock(stepLabel, loopMsg)
        updateBrowserHud(stepLabel)
    }

    private void updateLock(String stepLabel, String loopMsg = '') {
        File root = new File(rootEvidenceDir)
        Map sess = readJson(new File(root, 'SUITE_SESSION.json'))
        List recs = (sess?.records instanceof List) ? (List) sess.records : []
        int pass = recs.count { it.status == 'PASS' || it.status == 'AS_EXPECTED' }
        int fail = recs.count { it.status == 'FAIL' || it.status == 'CHECK_SCRIPT' }
        int skip = recs.count { it.status == 'SKIP' }
        int probe = recs.count { it.status == 'SUSPECT_DEFECT' }
        long startBase = (sess?.startedMs instanceof Number) ? ((Number) sess.startedMs).longValue() : suiteStartMs

        writeLock(root, [
            status      : 'RUNNING',
            suite       : sess?.suiteName ?: suiteName,
            module      : suiteName,
            tcId        : currentTcId ?: '-',
            tcName      : currentTcName ?: '-',
            currentStep : stepLabel,
            tcElapsedSec: currentTcId ? ((System.currentTimeMillis() - tcStartMs) / 1000.0).round(1) : 0,
            elapsedSec  : ((System.currentTimeMillis() - startBase) / 1000.0).round(1),
            pass        : pass,
            fail        : fail,
            skip        : skip,
            suspect     : probe,
            totalDone   : recs.size(),
            loopWarning : loopMsg,
            startedAt   : sess?.startedAt ?: nowStr(),
            updatedAt   : nowStr()
        ])
    }

    private void updateBrowserHud(String stepLabel) {
        if (inConfirm) return
        try {
            File root = new File(rootEvidenceDir)
            Map sess = readJson(new File(root, 'SUITE_SESSION.json'))
            List recs = (sess?.records instanceof List) ? (List) sess.records : []
            int pass = recs.count { it.status == 'PASS' || it.status == 'AS_EXPECTED' }
            int fail = recs.count { it.status == 'FAIL' || it.status == 'CHECK_SCRIPT' }
            String text = "${suiteName} | ${currentTcId ?: 'SETUP'} | ${stepLabel} | P:${pass} F:${fail}"
            JavascriptExecutor je = (JavascriptExecutor) drv()
            je.executeScript('''
                if (!document.body) return;
                var b = document.getElementById('g05_hud');
                if (!b) {
                    b = document.createElement('div');
                    b.id = 'g05_hud';
                    b.style.cssText = 'position:fixed;bottom:8px;left:8px;z-index:999999;background:rgba(15,23,42,0.88);color:#f8fafc;font:12px/1.4 Consolas,monospace;padding:6px 10px;border-radius:6px;border:1px solid #38bdf8;pointer-events:none;max-width:70vw;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;box-shadow:0 2px 8px rgba(0,0,0,0.35);';
                    document.body.appendChild(b);
                }
                b.textContent = arguments[0];
            ''', text)
        } catch (Throwable ignored) {
        }
    }

    private void appendRecordToLiveSession(Map rec) {
        File root = new File(rootEvidenceDir)
        File sessFile = new File(root, 'SUITE_SESSION.json')
        Map sess = readJson(sessFile) ?: [
            sessionId: runId, suiteName: suiteName, startedAt: nowStr(), startedMs: suiteStartMs,
            status: 'RUNNING', records: [], warnings: []
        ]
        List recs = (sess.records instanceof List) ? (List) sess.records : []
        recs << rec
        sess.records = recs
        if (!warnings.isEmpty()) {
            List sw = (sess.warnings instanceof List) ? (List) sess.warnings : []
            warnings.each { if (!(it in sw)) sw << it }
            sess.warnings = sw
        }
        writeJson(sessFile, sess)
        refreshLiveHtml()
    }

    private void refreshLiveHtml() {
        File root = new File(rootEvidenceDir)
        Map sess = readJson(new File(root, 'SUITE_SESSION.json')) ?: [suiteName: suiteName, startedAt: nowStr(), startedMs: suiteStartMs, status: 'RUNNING', records: [], warnings: []]
        renderHtmlReport(root, sess, readLock(root))
    }

    private static String escHtml(Object o) {
        String s = String.valueOf(o ?: '')
        return s.replace('&', '&amp;').replace('<', '&lt;').replace('>', '&gt;').replace('"', '&quot;')
    }

    static void renderHtmlReport(File root, Map sess, Map lock) {
        try {
            List recs = (sess.records instanceof List) ? (List) sess.records : []
            List warns = (sess.warnings instanceof List) ? (List) sess.warnings : []
            int pass = recs.count { it.status == 'PASS' || it.status == 'AS_EXPECTED' }
            int fail = recs.count { it.status == 'FAIL' || it.status == 'CHECK_SCRIPT' }
            int skip = recs.count { it.status == 'SKIP' }
            int suspect = recs.count { it.status == 'SUSPECT_DEFECT' }
            boolean isRunning = (sess.status == 'RUNNING')
            long startBase = (sess.startedMs instanceof Number) ? ((Number) sess.startedMs).longValue() : System.currentTimeMillis()
            double totalSec = ((System.currentTimeMillis() - startBase) / 1000.0).round(1)

            StringBuilder rowsHtml = new StringBuilder()
            recs.eachWithIndex { Map r, int idx ->
                String st = r.status ?: ''
                String badgeCls = (st in ['PASS', 'AS_EXPECTED']) ? 'pass' : ((st in ['FAIL', 'CHECK_SCRIPT']) ? 'fail' : (st == 'SUSPECT_DEFECT' ? 'warn' : 'skip'))
                String traceStr = (r.trace instanceof List && !r.trace.isEmpty()) ? ((List) r.trace).join('\n') : ''
                String shotRel = r.screenshot ? escHtml(r.screenshot) : ''
                String detailsHtml = ''
                if (r.reason || traceStr || shotRel) {
                    detailsHtml = "<details${badgeCls == 'fail' ? ' open' : ''}><summary>${escHtml(r.reason ?: 'Chi tiet buoc chay')}</summary>"
                    if (r.url) detailsHtml += "<div class='meta'>URL: ${escHtml(r.url)}</div>"
                    if (traceStr) detailsHtml += "<pre class='trace'>${escHtml(traceStr)}</pre>"
                    if (shotRel) detailsHtml += "<div><a href='${shotRel}' target='_blank'><img class='shot' src='${shotRel}' alt='screenshot'/></a></div>"
                    detailsHtml += "</details>"
                }
                rowsHtml.append("<tr data-status='${escHtml(st)}'>")
                    .append("<td>${idx + 1}</td>")
                    .append("<td>${escHtml(r.module)}</td>")
                    .append("<td><b>${escHtml(r.id)}</b></td>")
                    .append("<td>${escHtml(r.name)}</td>")
                    .append("<td><span class='badge ${badgeCls}'>${escHtml(st)}</span></td>")
                    .append("<td>${escHtml(r.durationSec ?: 0)}s</td>")
                    .append("<td>${detailsHtml}</td>")
                    .append("</tr>\n")
            }

            String warnsHtml = warns.isEmpty()
                ? "<div class='ok-box'>Khong phat hien vong lap hay buoc nao bi treo bat thuong.</div>"
                : "<div class='warn-box'><b>Canh bao cham / nghi ngo vong lap (${warns.size()}):</b><ul>" + warns.collect { "<li>${escHtml(it)}</li>" }.join('') + "</ul></div>"

            String refreshTag = isRunning ? '<meta http-equiv="refresh" content="3">' : ''
            String statusBanner = isRunning
                ? "<div class='live-bar running'>DANG CHAY: <b>${escHtml(lock.module ?: sess.suiteName)}</b> | TC: <b>${escHtml(lock.tcId ?: '-')}</b> | Buoc: <b>${escHtml(lock.currentStep ?: '-')}</b> | Da chay: <b>${totalSec}s</b> (tu dong cap nhat moi 3s)</div>"
                : "<div class='live-bar done'>HOAN TAT: <b>${escHtml(sess.suiteName)}</b> | Tong thoi gian: <b>${totalSec}s</b> | Ket thuc luc ${escHtml(sess.finishedAt ?: nowStr())}</div>"

            String html = """<!DOCTYPE html>
<html lang="vi">
<head>
<meta charset="UTF-8">
${refreshTag}
<title>Group 05 - Live Automation Report (${escHtml(sess.suiteName)})</title>
<style>
  body { font-family: Segoe UI, Arial, sans-serif; margin: 18px; background: #0f172a; color: #e2e8f0; }
  h1 { margin: 0 0 10px 0; font-size: 20px; color: #38bdf8; }
  .live-bar { padding: 10px 14px; border-radius: 8px; margin-bottom: 14px; font-size: 14px; }
  .live-bar.running { background: #1e3a8a; border: 1px solid #60a5fa; }
  .live-bar.done { background: #064e3b; border: 1px solid #34d399; }
  .cards { display: flex; gap: 10px; flex-wrap: wrap; margin-bottom: 14px; }
  .card { background: #1e293b; border: 1px solid #334155; border-radius: 8px; padding: 10px 16px; min-width: 110px; }
  .card .num { font-size: 22px; font-weight: 700; }
  .card.pass .num { color: #4ade80; }
  .card.fail .num { color: #f87171; }
  .card.warn .num { color: #fbbf24; }
  .card.skip .num { color: #94a3b8; }
  .ok-box { background: #052e16; border: 1px solid #16a34a; padding: 8px 12px; border-radius: 6px; margin-bottom: 12px; font-size: 13px; }
  .warn-box { background: #451a03; border: 1px solid #f59e0b; padding: 8px 12px; border-radius: 6px; margin-bottom: 12px; font-size: 13px; }
  .filters { margin-bottom: 10px; display: flex; gap: 8px; align-items: center; }
  .filters button { background: #334155; color: #f8fafc; border: 0; padding: 6px 12px; border-radius: 6px; cursor: pointer; }
  .filters button:hover { background: #475569; }
  .filters input { background: #1e293b; color: #f8fafc; border: 1px solid #475569; padding: 6px 10px; border-radius: 6px; width: 260px; }
  table { width: 100%; border-collapse: collapse; background: #1e293b; font-size: 13px; }
  th, td { border: 1px solid #334155; padding: 7px 9px; text-align: left; vertical-align: top; }
  th { background: #0f172a; position: sticky; top: 0; }
  .badge { padding: 2px 8px; border-radius: 999px; font-weight: 600; font-size: 11px; display: inline-block; }
  .badge.pass { background: #166534; color: #dcfce7; }
  .badge.fail { background: #991b1b; color: #fee2e2; }
  .badge.warn { background: #92400e; color: #fef3c7; }
  .badge.skip { background: #475569; color: #e2e8f0; }
  .trace { background: #0f172a; padding: 8px; border-radius: 6px; font-size: 11px; overflow-x: auto; max-height: 220px; white-space: pre-wrap; color: #cbd5e1; }
  .meta { font-size: 11px; color: #94a3b8; margin-top: 4px; }
  .shot { max-width: 340px; border: 1px solid #475569; border-radius: 4px; margin-top: 6px; }
  summary { cursor: pointer; color: #fca5a5; }
</style>
</head>
<body>
  <h1>Group 05 - MahoCommerce Automation Live Report</h1>
  ${statusBanner}
  <div class="cards">
    <div class="card"><div class="num">${recs.size()}</div><div>Tong da chay</div></div>
    <div class="card pass"><div class="num">${pass}</div><div>PASS</div></div>
    <div class="card fail"><div class="num">${fail}</div><div>FAIL</div></div>
    <div class="card warn"><div class="num">${suspect}</div><div>SUSPECT DEFECT</div></div>
    <div class="card skip"><div class="num">${skip}</div><div>SKIP</div></div>
  </div>
  ${warnsHtml}
  <div class="filters">
    <button onclick="filterRows('ALL')">Tat ca</button>
    <button onclick="filterRows('FAIL')">Chi xem FAIL</button>
    <button onclick="filterRows('PASS')">Chi xem PASS</button>
    <input id="q" placeholder="Tim theo TC ID, module, mo ta..." oninput="searchRows()"/>
  </div>
  <table id="tbl">
    <thead><tr><th>#</th><th>Module / Thanh vien</th><th>TC ID</th><th>Mo ta</th><th>Ket qua</th><th>Thoi gian</th><th>Chi tiet loi / Trace buoc chay</th></tr></thead>
    <tbody>
      ${rowsHtml.toString()}
    </tbody>
  </table>
<script>
function filterRows(mode){
  document.querySelectorAll('#tbl tbody tr').forEach(function(tr){
    var st = tr.getAttribute('data-status') || '';
    if (mode === 'ALL') tr.style.display = '';
    else if (mode === 'FAIL') tr.style.display = (st === 'FAIL' || st === 'CHECK_SCRIPT') ? '' : 'none';
    else if (mode === 'PASS') tr.style.display = (st === 'PASS' || st === 'AS_EXPECTED') ? '' : 'none';
  });
}
function searchRows(){
  var q = document.getElementById('q').value.toLowerCase();
  document.querySelectorAll('#tbl tbody tr').forEach(function(tr){
    tr.style.display = tr.innerText.toLowerCase().indexOf(q) >= 0 ? '' : 'none';
  });
}
</script>
</body>
</html>"""
            new File(root, 'LIVE_REPORT.html').setText(html, 'UTF-8')
        } catch (Throwable ignored) {
        }
    }

    private static Object safeGlobal(String name, Object fallback) {
        try {
            def v = GlobalVariable."${name}"
            return (v != null && v.toString().trim()) ? v : fallback
        } catch (Throwable ignored) {
            return fallback
        }
    }

    private static String normalizeAdminUrl(String u) {
        return u.endsWith('/') ? u : (u + '/')
    }

    WebDriver drv() {
        return DriverFactory.getWebDriver()
    }

    Object js(String script, Object... args) {
        JavascriptExecutor je = (JavascriptExecutor) drv()
        return (args == null || args.length == 0) ? je.executeScript(script) : je.executeScript(script, args)
    }

    static String uid() {
        return "${System.currentTimeMillis().toString()[-8..-1]}${(int) (Math.random() * 90 + 10)}"
    }

    void pause(long ms = 250L) {
        Thread.sleep(ms)
    }

    // =========================================================================
    // BROWSER, LOGIN & OVERLAYS
    // =========================================================================

    void openAndLogin() {
        traceStep('openBrowser & loginAdmin')
        WebUI.openBrowser('')
        WebUI.maximizeWindow()
        loginAdmin()
    }

    void closeBrowserSafe() {
        try {
            WebUI.closeBrowser()
        } catch (Throwable ignored) {
        }
    }

    void dismissPopups() {
        try {
            js('''
                var btn = document.querySelector('#message-popup-window a[title="close"], #message-popup-window .message-popup-head a, #message-popup-window button');
                if (btn) { try { btn.click(); } catch(e) {} }
                ['message-popup-window-mask', 'message-popup-window'].forEach(function(id) {
                    var el = document.getElementById(id);
                    if (el && el.parentNode) el.parentNode.removeChild(el);
                });
            ''')
        } catch (Throwable ignored) {
        }
    }

    boolean isAlertOpen() {
        try {
            drv().switchTo().alert()
            return true
        } catch (Throwable ignored) {
            return false
        }
    }

    void waitIdle(int maxMs = 6000) {
        if (inConfirm) return
        long end = System.currentTimeMillis() + maxMs
        Thread.sleep(40)
        while (System.currentTimeMillis() < end) {
            try {
                Boolean ok = js('''
                    var m = document.querySelector('#loading-mask, .loading-mask, .ajax-loading');
                    var maskHidden = !m || m.offsetParent === null || window.getComputedStyle(m).display === 'none';
                    var ajaxIdle = !(window.Ajax && Ajax.activeRequestCount > 0);
                    var jqIdle = !(window.jQuery && jQuery.active > 0);
                    return document.readyState === 'complete' && maskHidden && ajaxIdle && jqIdle;
                ''') as Boolean
                if (ok) return
            } catch (UnhandledAlertException ignored) {
                return
            } catch (Throwable ignored) {
            }
            Thread.sleep(70)
        }
    }

    void loginAdmin() {
        long t0 = System.currentTimeMillis()
        long deadline = System.currentTimeMillis() + 75_000L
        while (true) {
            try {
                WebUI.navigateToUrl(adminUrl)
                waitIdle(4000)
            } catch (Throwable ignored) {
            }
            WebElement userEl = findVisible(By.cssSelector('#username, input[name="login[username]"]'), 3)
            if (userEl != null) {
                WebElement passEl = must(By.cssSelector('#login, input[name="login[password]"]'), 'Password input', 5)
                userEl.clear()
                userEl.sendKeys(username)
                passEl.clear()
                passEl.sendKeys(password)
                WebElement submitBtn = findVisible(By.cssSelector('input[type="submit"], button[type="submit"]'), 2)
                if (submitBtn != null) {
                    clickEl(submitBtn)
                } else {
                    passEl.sendKeys(Keys.ENTER)
                }
                must(By.cssSelector('#nav'), 'Admin navigation menu (#nav)', 25)
                dismissPopups()
                waitIdle(3000)
                traceStep('loginAdmin OK', System.currentTimeMillis() - t0)
                return
            }
            if (findVisible(By.cssSelector('#nav'), 2) != null) {
                dismissPopups()
                return
            }
            String body = bodyText()
            if (!body.toLowerCase().contains('demo is resetting') || System.currentTimeMillis() > deadline) {
                throw new AssertionError("Khong the dang nhap Maho Admin tai ${adminUrl}. URL hien tai: ${drv().getCurrentUrl()}")
            }
            traceStep('Cho Demo is resetting (5s)...')
            Thread.sleep(5000)
        }
    }

    void ensureLoggedIn() {
        try {
            acceptAnyAlert()
            List<String> handles = drv().getWindowHandles().toList()
            if (handles.size() > 1) {
                for (int i = 1; i < handles.size(); i++) {
                    try {
                        drv().switchTo().window(handles[i])
                        drv().close()
                    } catch (Throwable ignored) {
                    }
                }
                drv().switchTo().window(handles[0])
            }
            WebUI.navigateToUrl(adminUrl)
            waitIdle(3000)
            if (findVisible(By.cssSelector('#username, input[name="login[username]"]'), 1) != null ||
                findVisible(By.cssSelector('#nav'), 2) == null) {
                loginAdmin()
            } else {
                dismissPopups()
            }
        } catch (Throwable t) {
            loginAdmin()
        }
    }

    // =========================================================================
    // NAVIGATION & MENU
    // =========================================================================

    void goToMenu(String topMenu, String subMenu) {
        long t0 = System.currentTimeMillis()
        acceptAnyAlert()
        dismissPopups()
        must(By.cssSelector('#nav'), 'Admin menu (#nav)', 15)
        String href = js('''
            var topTarget = arguments[0].trim().toLowerCase();
            var subTarget = arguments[1].trim().toLowerCase();
            var topLinks = document.querySelectorAll('#nav > li > a');
            for (var i = 0; i < topLinks.length; i++) {
                var topText = (topLinks[i].textContent || '').trim().toLowerCase();
                if (topText === topTarget || topText.indexOf(topTarget) >= 0) {
                    var li = topLinks[i].parentElement;
                    var subLinks = li ? li.querySelectorAll('ul a') : [];
                    for (var j = 0; j < subLinks.length; j++) {
                        var subText = (subLinks[j].textContent || '').trim().toLowerCase();
                        if (subText === subTarget) return subLinks[j].href || '';
                    }
                    for (var k = 0; k < subLinks.length; k++) {
                        var subText2 = (subLinks[k].textContent || '').trim().toLowerCase();
                        if (subText2.indexOf(subTarget) >= 0) return subLinks[k].href || '';
                    }
                }
            }
            return '';
        ''', topMenu, subMenu) as String

        if (href && !href.endsWith('#') && !href.startsWith('javascript')) {
            WebUI.navigateToUrl(href)
            waitIdle(5000)
            dismissPopups()
            traceStep("goToMenu(${topMenu} > ${subMenu})", System.currentTimeMillis() - t0)
            return
        }

        WebElement topEl = must(By.xpath("//ul[@id='nav']/li/a[contains(normalize-space(.),'${topMenu}')]"), "Menu ${topMenu}", 10)
        try {
            new Actions(drv()).moveToElement(topEl).perform()
        } catch (Throwable ignored) {
        }
        pause(400)
        WebElement subEl = findVisible(By.xpath("//ul[@id='nav']//a[normalize-space(.)='${subMenu}']"), 3)
        if (subEl == null) {
            clickEl(topEl)
            subEl = must(By.xpath("//ul[@id='nav']//a[contains(normalize-space(.),'${subMenu}')]"), "Submenu ${subMenu}", 8)
        }
        clickEl(subEl)
        waitIdle(5000)
        dismissPopups()
        traceStep("goToMenu(${topMenu} > ${subMenu})", System.currentTimeMillis() - t0)
    }

    void goToRoute(String route) {
        long t0 = System.currentTimeMillis()
        acceptAnyAlert()
        dismissPopups()
        must(By.cssSelector('#nav'), 'Admin menu (#nav)', 15)
        String adminPath = new URL(adminUrl).getPath().replaceAll('/$', '')
        String patternStr = "^https?://[^/]+${Pattern.quote(adminPath)}/${route}/(index/)?(key/[^/]+/?)?(\\?.*)?\$"
        Pattern re = Pattern.compile(patternStr)
        String foundUrl = null
        for (int attempt = 0; attempt < 4 && !foundUrl; attempt++) {
            List<String> hrefs = (js("return [].slice.call(document.querySelectorAll('a[href]')).map(function(a){return a.href;});") ?: []) as List<String>
            foundUrl = hrefs.find { String h -> re.matcher(h).matches() }
            if (!foundUrl) pause(500)
        }
        if (!foundUrl) {
            throw new AssertionError("Khong tim thay link menu cho route '${route}' tai ${drv().getCurrentUrl()}")
        }
        WebUI.navigateToUrl(foundUrl)
        waitIdle(5000)
        dismissPopups()
        traceStep("goToRoute(${route})", System.currentTimeMillis() - t0)
    }

    // =========================================================================
    // ELEMENT LOOKUP & INTERACTION
    // =========================================================================

    WebElement findVisible(By by, int timeoutSec = 8) {
        long end = System.currentTimeMillis() + timeoutSec * 1000L
        while (true) {
            try {
                for (WebElement e : drv().findElements(by)) {
                    if (e.isDisplayed()) return e
                }
            } catch (UnhandledAlertException uae) {
                throw uae
            } catch (Throwable ignored) {
            }
            if (System.currentTimeMillis() >= end) return null
            Thread.sleep(100)
        }
    }

    WebElement findAttached(By by, int timeoutSec = 8) {
        long end = System.currentTimeMillis() + timeoutSec * 1000L
        while (true) {
            try {
                List<WebElement> els = drv().findElements(by)
                if (!els.isEmpty()) return els[0]
            } catch (UnhandledAlertException uae) {
                throw uae
            } catch (Throwable ignored) {
            }
            if (System.currentTimeMillis() >= end) return null
            Thread.sleep(100)
        }
    }

    List<WebElement> findAllVisible(By by) {
        try {
            return drv().findElements(by).findAll { it.isDisplayed() }
        } catch (Throwable ignored) {
            return []
        }
    }

    WebElement must(By by, String desc, int timeoutSec = 10) {
        WebElement e = findVisible(by, timeoutSec)
        if (e == null) {
            throw new AssertionError("Khong tim thay phan tu hien thi: ${desc} (${by})")
        }
        return e
    }

    WebElement mustAttached(By by, String desc, int timeoutSec = 10) {
        WebElement e = findAttached(by, timeoutSec)
        if (e == null) {
            throw new AssertionError("Khong tim thay phan tu trong DOM: ${desc} (${by})")
        }
        return e
    }

    void scrollCenter(WebElement e) {
        try {
            js("arguments[0].scrollIntoView({block:'center', inline:'nearest'});", e)
        } catch (Throwable ignored) {
        }
    }

    void clickEl(WebElement e) {
        scrollCenter(e)
        pause(60)
        try {
            e.click()
        } catch (UnhandledAlertException uae) {
            throw uae
        } catch (Throwable ignored) {
            js("arguments[0].click();", e)
        }
        if (!inConfirm) {
            waitIdle(4500)
        }
    }

    void fillEl(WebElement e, String value) {
        scrollCenter(e)
        String v = value ?: ''
        if (v.length() > 200) {
            js('''
                var el = arguments[0], val = arguments[1];
                el.focus();
                el.value = val;
                el.dispatchEvent(new Event('input', {bubbles: true}));
                el.dispatchEvent(new Event('change', {bubbles: true}));
            ''', e, v)
        } else {
            e.clear()
            if (v.length() > 0) {
                e.sendKeys(v)
            } else {
                js("arguments[0].dispatchEvent(new Event('input', {bubbles: true})); arguments[0].dispatchEvent(new Event('change', {bubbles: true}));", e)
            }
        }
        pause(80)
    }

    void setCheckbox(WebElement e, boolean checked) {
        scrollCenter(e)
        if (e.isSelected() != checked) {
            try {
                e.click()
            } catch (Throwable ignored) {
                js("arguments[0].checked = arguments[1]; arguments[0].dispatchEvent(new Event('change', {bubbles: true}));", e, checked)
            }
            pause(80)
        }
    }

    void selectByLabel(WebElement e, String labelText) {
        scrollCenter(e)
        Select s = new Select(e)
        if (s.isMultiple()) s.deselectAll()
        def opt = s.options.find { it.text.trim().equalsIgnoreCase(labelText.trim()) }
        if (opt == null) {
            opt = s.options.find { it.text.trim().toLowerCase().contains(labelText.trim().toLowerCase()) }
        }
        if (opt == null) {
            throw new AssertionError("Khong co option '${labelText}' trong select")
        }
        s.selectByVisibleText(opt.text)
        js("arguments[0].dispatchEvent(new Event('change', {bubbles: true}));", e)
        pause(100)
    }

    void selectMultipleByLabels(WebElement e, List<String> labels) {
        scrollCenter(e)
        Select s = new Select(e)
        if (s.isMultiple()) s.deselectAll()
        for (String lbl : labels) {
            def opt = s.options.find { it.text.trim().equalsIgnoreCase(lbl.trim()) }
            if (opt == null) opt = s.options.find { it.text.trim().toLowerCase().contains(lbl.trim().toLowerCase()) }
            if (opt == null) throw new AssertionError("Khong co option '${lbl}' trong multi-select")
            s.selectByVisibleText(opt.text)
        }
        js("arguments[0].dispatchEvent(new Event('change', {bubbles: true}));", e)
        pause(100)
    }

    void selectByValue(WebElement e, String value) {
        scrollCenter(e)
        Select s = new Select(e)
        s.selectByValue(value)
        js("arguments[0].dispatchEvent(new Event('change', {bubbles: true}));", e)
        pause(100)
    }

    void selectFirstNonEmpty(WebElement e) {
        scrollCenter(e)
        Select s = new Select(e)
        def opt = s.options.find { (it.getAttribute('value') ?: '').trim() != '' && it.isEnabled() }
        if (opt == null) throw new AssertionError('Khong co option hop le trong select')
        s.selectByValue(opt.getAttribute('value'))
        js("arguments[0].dispatchEvent(new Event('change', {bubbles: true}));", e)
        pause(100)
    }

    // =========================================================================
    // BUTTONS, LABELS & TABS
    // =========================================================================

    WebElement findBtn(String regexPattern, String containerCss = null, int timeoutSec = 8) {
        Pattern p = Pattern.compile(regexPattern, Pattern.CASE_INSENSITIVE)
        long end = System.currentTimeMillis() + timeoutSec * 1000L
        String scope = containerCss ? "${containerCss} " : ''
        By by = By.cssSelector("${scope}button, ${scope}input[type='button'], ${scope}input[type='submit'], ${scope}a.form-button, ${scope}[role='button']")
        while (true) {
            try {
                for (WebElement el : drv().findElements(by)) {
                    if (!el.isDisplayed()) continue
                    String txt = (el.getText() ?: '').trim()
                    if (!txt) txt = (el.getAttribute('value') ?: '').trim()
                    if (!txt) txt = (el.getAttribute('title') ?: '').trim()
                    if (p.matcher(txt).matches() || p.matcher(txt).find()) {
                        return el
                    }
                }
            } catch (UnhandledAlertException uae) {
                throw uae
            } catch (Throwable ignored) {
            }
            if (System.currentTimeMillis() >= end) return null
            Thread.sleep(100)
        }
    }

    WebElement mustBtn(String regexPattern, String containerCss = null, int timeoutSec = 8) {
        WebElement b = findBtn(regexPattern, containerCss, timeoutSec)
        if (b == null) throw new AssertionError("Khong tim thay nut khop /${regexPattern}/")
        return b
    }

    void clickBtn(String regexPattern, String containerCss = null, int timeoutSec = 8) {
        clickEl(mustBtn(regexPattern, containerCss, timeoutSec))
    }

    WebElement findHeaderBtn(String regexPattern, int timeoutSec = 8) {
        return findBtn(regexPattern, '.content-buttons, .content-header', timeoutSec)
    }

    WebElement mustHeaderBtn(String regexPattern, int timeoutSec = 8) {
        WebElement b = findHeaderBtn(regexPattern, timeoutSec)
        if (b == null) b = findBtn(regexPattern, null, 2)
        if (b == null) throw new AssertionError("Khong tim thay nut header khop /${regexPattern}/")
        return b
    }

    void clickHeaderBtn(String regexPattern, int timeoutSec = 8) {
        clickEl(mustHeaderBtn(regexPattern, timeoutSec))
    }

    WebElement fieldByLabel(String labelPattern, int timeoutSec = 8) {
        Pattern p = Pattern.compile(labelPattern, Pattern.CASE_INSENSITIVE)
        long end = System.currentTimeMillis() + timeoutSec * 1000L
        while (true) {
            try {
                for (WebElement lbl : drv().findElements(By.tagName('label'))) {
                    if (!lbl.isDisplayed()) continue
                    String t = (lbl.getText() ?: '').replace('*', '').trim()
                    if (p.matcher(t).matches() || p.matcher(t).find()) {
                        String forId = lbl.getAttribute('for')
                        if (forId) {
                            WebElement target = findVisible(By.id(forId), 1)
                            if (target != null) return target
                        }
                    }
                }
            } catch (UnhandledAlertException uae) {
                throw uae
            } catch (Throwable ignored) {
            }
            if (System.currentTimeMillis() >= end) break
            Thread.sleep(100)
        }
        throw new AssertionError("Khong tim thay o nhap theo label /${labelPattern}/")
    }

    void openTab(String tabPattern) {
        Pattern p = Pattern.compile(tabPattern, Pattern.CASE_INSENSITIVE)
        for (WebElement a : drv().findElements(By.cssSelector('[id$="info_tabs"] a, [id$="_tabs"] a, .tabs a, ul.tabs a, a.tab-item-link'))) {
            if (!a.isDisplayed()) continue
            String txt = (a.getText() ?: '').trim()
            if (p.matcher(txt).find()) {
                clickEl(a)
                return
            }
        }
        throw new AssertionError("Khong tim thay tab /${tabPattern}/")
    }

    // =========================================================================
    // GRID HELPERS
    // =========================================================================

    void resetFilterIfPresent(String scopeCss = null) {
        WebElement b = findBtn('^\\s*Reset Filter\\s*$', scopeCss, 0)
        if (b != null) {
            try {
                String scope = scopeCss ? "${scopeCss} " : ''
                Boolean dirty = js('''
                    var els = document.querySelectorAll(arguments[0] + 'tr.filter input, ' + arguments[0] + 'tr.filter select');
                    for (var i = 0; i < els.length; i++) {
                        if ((els[i].value || '').trim() !== '') return true;
                    }
                    return false;
                ''', scope) as Boolean
                if (!dirty) return
            } catch (Throwable ignored) {
            }
            clickEl(b)
            waitIdle(4000)
        }
    }

    void clickSearchBtn(String scopeCss = null) {
        clickBtn('^\\s*Search\\s*$', scopeCss, 8)
        waitIdle(4000)
        pause(150)
    }

    List<String> gridHeaders(String tableCss = 'table.data') {
        must(By.cssSelector("${tableCss} tr.headings th"), 'Grid headers', 12)
        return (js("return [].slice.call(document.querySelectorAll(arguments[0] + ' tr.headings th')).map(function(th){return (th.innerText||'').trim();});", tableCss) ?: []) as List<String>
    }

    int gridColIndex(String tableCss, String headerRegex) {
        Pattern p = Pattern.compile(headerRegex, Pattern.CASE_INSENSITIVE)
        List<String> hdrs = gridHeaders(tableCss)
        for (int i = 0; i < hdrs.size(); i++) {
            if (p.matcher(hdrs[i]).find()) return i
        }
        throw new AssertionError("Khong tim thay cot '${headerRegex}' trong ${tableCss}. Cot hien co: ${hdrs}")
    }

    void filterGridByColName(String inputName, String value, String containerCss = '') {
        String css = containerCss ? "${containerCss} input[name='${inputName}']" : "input[name='${inputName}']"
        WebElement box = must(By.cssSelector(css), "Filter input ${inputName}", 10)
        fillEl(box, value)
        box.sendKeys(Keys.ENTER)
        waitIdle(4500)
        pause(200)
    }

    void filterGridByHeader(String tableCss, String headerRegex, String value, String searchScopeCss = null) {
        int idx = gridColIndex(tableCss, headerRegex)
        WebElement filterRow = must(By.cssSelector("${tableCss} thead tr.filter"), 'Grid filter row', 8)
        List<WebElement> cells = filterRow.findElements(By.xpath('./th | ./td'))
        if (idx >= cells.size()) throw new AssertionError("Index cot ${idx} vuot qua so o filter ${cells.size()}")
        WebElement field = cells[idx].findElement(By.cssSelector('input, select'))
        if (field.getTagName().equalsIgnoreCase('select')) {
            selectByLabel(field, value)
        } else {
            fillEl(field, value)
        }
        clickSearchBtn(searchScopeCss)
    }

    List<WebElement> gridDataRows(String tableCss = 'table.data') {
        try {
            return drv().findElements(By.cssSelector("${tableCss} tbody tr")).findAll { WebElement tr ->
                if (!tr.isDisplayed()) return false
                String cls = tr.getAttribute('class') ?: ''
                if (cls.contains('empty-text')) return false
                String txt = (tr.getText() ?: '').trim().toLowerCase()
                return !txt.contains('no records found')
            }
        } catch (Throwable ignored) {
            return []
        }
    }

    // =========================================================================
    // DIALOGS, MESSAGES & ASSERTIONS
    // =========================================================================

    String acceptAnyAlert() {
        try {
            Alert a = drv().switchTo().alert()
            lastAlertText = a.getText() ?: ''
            a.accept()
            return lastAlertText
        } catch (Throwable ignored) {
            return ''
        }
    }

    boolean confirmAction(Closure action, boolean accept = true) {
        long t0 = System.currentTimeMillis()
        boolean seen = false
        lastAlertText = ''
        inConfirm = true
        try {
            try {
                action.call()
            } catch (UnhandledAlertException ignored) {
                seen = true
            }
            // Immediately check native browser alert (every 50ms up to 1.5s)
            long end = System.currentTimeMillis() + 1500L
            while (System.currentTimeMillis() < end) {
                try {
                    Alert a = drv().switchTo().alert()
                    lastAlertText = a.getText() ?: ''
                    if (accept) a.accept() else a.dismiss()
                    seen = true
                    break
                } catch (NoAlertPresentException ignored) {
                    Thread.sleep(50)
                }
            }
            // Fallback: custom modal dialog if visible on page
            if (!seen) {
                String btnRegex = accept ? '^(OK|Yes|Confirm|Delete)$' : '^(Cancel|No)$'
                WebElement modalBtn = findBtn(btnRegex, 'dialog[open], [role="dialog"], .message-popup', 1)
                if (modalBtn != null) {
                    seen = true
                    try { modalBtn.click() } catch (Throwable ignored) { js("arguments[0].click();", modalBtn) }
                }
            }
        } finally {
            inConfirm = false
        }
        waitIdle(4500)
        traceStep("confirmAction(accept=${accept}) [seen=${seen}]", System.currentTimeMillis() - t0)
        return seen
    }

    String bodyText() {
        try {
            return (js('return document.body ? document.body.innerText : "";') ?: '') as String
        } catch (Throwable ignored) {
            return ''
        }
    }

    boolean hasVisibleText(String regexPattern, int timeoutSec = 8) {
        Pattern p = Pattern.compile(regexPattern, Pattern.CASE_INSENSITIVE | Pattern.DOTALL)
        long end = System.currentTimeMillis() + timeoutSec * 1000L
        while (true) {
            if (p.matcher(bodyText()).find()) return true
            if (System.currentTimeMillis() >= end) return false
            Thread.sleep(120)
        }
    }

    void expectText(String regexPattern, int timeoutSec = 10) {
        if (!hasVisibleText(regexPattern, timeoutSec)) {
            throw new AssertionError("Khong thay text khop /${regexPattern}/ tren trang")
        }
    }

    boolean hasSavedMessage(int timeoutSec = 10) {
        long end = System.currentTimeMillis() + timeoutSec * 1000L
        while (true) {
            WebElement ok = findVisible(By.cssSelector('.success-msg, li.success-msg, .messages .success, .notice-msg.success'), 0)
            if (ok != null && (ok.getText() ?: '').trim().length() > 0) return true
            if (Pattern.compile('(has been|was) saved', Pattern.CASE_INSENSITIVE).matcher(bodyText()).find()) return true
            if (System.currentTimeMillis() >= end) return false
            Thread.sleep(150)
        }
    }

    void expectSaved(int timeoutSec = 12) {
        if (!hasSavedMessage(timeoutSec)) {
            throw new AssertionError("Khong thay thong bao luu thanh cong (has been saved). URL: ${drv().getCurrentUrl()}")
        }
    }

    void expectDeleted(int timeoutSec = 12) {
        if (!hasVisibleText('(has been|was) deleted', timeoutSec)) {
            throw new AssertionError("Khong thay thong bao xoa thanh cong (has been deleted)")
        }
    }

    boolean isBlocked(String errRegex = 'required|valid|characters|already|exist|select|date|error|at least|0 or greater', List<String> fallbackTabs = []) {
        waitIdle(2500)
        pause(200)
        if (hasSavedMessage(0)) return false
        Pattern p = Pattern.compile(errRegex, Pattern.CASE_INSENSITIVE)
        boolean hasMsg = p.matcher(bodyText()).find()
        boolean hasAdvice = !findAllVisible(By.cssSelector('.validation-advice, .error-msg, .messages .error')).isEmpty()
        boolean hasInvalid = (js("return document.querySelectorAll('input:invalid, select:invalid').length > 0;") as Boolean)
        if (!hasMsg && !hasAdvice && !hasInvalid) {
            String hiddenAdvice = (js("return [].slice.call(document.querySelectorAll('.validation-advice, .error-msg')).map(function(e){return e.textContent||'';}).join(' ');") ?: '') as String
            if (p.matcher(hiddenAdvice).find()) return true
            for (String tab : fallbackTabs) {
                try {
                    openTab(tab)
                    pause(200)
                    if (p.matcher(bodyText()).find() || !findAllVisible(By.cssSelector('.validation-advice, .error-msg')).isEmpty()) {
                        return true
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        return hasMsg || hasAdvice || hasInvalid
    }

    void noFatalError() {
        String txt = bodyText()
        if (Pattern.compile('fatal error|internal server error', Pattern.CASE_INSENSITIVE).matcher(txt).find()) {
            throw new AssertionError('Trang gap loi he thong (fatal/internal server error)')
        }
    }

    static void check(boolean cond, String message) {
        if (!cond) {
            throw new AssertionError(message)
        }
    }

    String screenshot(String name) {
        try {
            String safeName = name.replaceAll('[^a-zA-Z0-9._-]', '_')
            String fullPath = "${evidenceDir}/${safeName}.png"
            WebUI.takeScreenshot(fullPath)
            return "${suiteName}_${runId}/${safeName}.png"
        } catch (Throwable ignored) {
            return ''
        }
    }

    // =========================================================================
    // TEST CASE RUNNER & REPORT
    // =========================================================================

    void runTC(String id, String name, Closure body) {
        currentTcId = id
        currentTcName = name
        tcStartMs = System.currentTimeMillis()
        tcSteps = []
        tcStepFreq = [:]
        traceStep("START: ${name}")
        KeywordUtil.logInfo("========== [${suiteName}] ${id}: ${name} ==========")
        try {
            acceptAnyAlert()
            body.call()
            double sec = ((System.currentTimeMillis() - tcStartMs) / 1000.0).round(2)
            results << [id, name, 'PASS', '']
            appendRecordToLiveSession([
                module: suiteName, id: id, name: name, status: 'PASS',
                durationSec: sec, reason: '', trace: new ArrayList(tcSteps), url: ''
            ])
            appendLog(new File(rootEvidenceDir), "[${nowStr()}] [${suiteName}] [${id}] PASS (${sec}s)")
            KeywordUtil.logInfo("[PASS] ${id} - ${name} (${sec}s)")
        } catch (Throwable t) {
            double sec = ((System.currentTimeMillis() - tcStartMs) / 1000.0).round(2)
            String msg = String.valueOf(t.getMessage() ?: t.class.simpleName).replaceAll('[\\r\\n]+', ' ').trim()
            String errUrl = ''
            try { errUrl = drv().getCurrentUrl() } catch (Throwable ignored) {}
            acceptAnyAlert()
            String shotRel = screenshot("${id}_FAIL")
            results << [id, name, 'FAIL', msg]
            appendRecordToLiveSession([
                module: suiteName, id: id, name: name, status: 'FAIL',
                durationSec: sec, reason: msg, trace: new ArrayList(tcSteps), url: errUrl, screenshot: shotRel
            ])
            appendLog(new File(rootEvidenceDir), "[${nowStr()}] [${suiteName}] [${id}] FAIL (${sec}s): ${msg}")
            KeywordUtil.markWarning("[FAIL] ${id} - ${name} --> ${msg}")
        } finally {
            currentTcId = ''
            currentTcName = ''
        }
    }

    void recordCustomResult(String id, String name, String status, String reason = '', double durationSec = 0.0, String shotRel = '') {
        results << [id, name, status, reason]
        appendRecordToLiveSession([
            module: suiteName, id: id, name: name, status: status,
            durationSec: durationSec, reason: reason, trace: new ArrayList(tcSteps), url: '', screenshot: shotRel
        ])
    }

    void runSkipped(String id, String name, String reason) {
        results << [id, name, 'SKIP', reason]
        appendRecordToLiveSession([
            module: suiteName, id: id, name: name, status: 'SKIP',
            durationSec: 0, reason: reason, trace: [], url: ''
        ])
        appendLog(new File(rootEvidenceDir), "[${nowStr()}] [${suiteName}] [${id}] SKIP: ${reason}")
        KeywordUtil.logInfo("[SKIP] ${id} - ${name} (${reason})")
    }

    void finishReport(boolean failOnError = true) {
        int pass = results.count { it[2] == 'PASS' }
        int fail = results.count { it[2] == 'FAIL' }
        int skip = results.count { it[2] == 'SKIP' }

        File csv = new File("${evidenceDir}/${suiteName}_result.csv")
        List<String> lines = ['ID,Name,Status,Reason']
        results.each { List<String> r ->
            lines << r.collect { '"' + String.valueOf(it).replace('"', '""') + '"' }.join(',')
        }
        csv.setText(lines.join('\n'), 'UTF-8')

        File root = new File(rootEvidenceDir)
        appendLog(root, "[${nowStr()}] <<< Ket thuc ${suiteName}: Tong ${results.size()} | PASS ${pass} | FAIL ${fail} | SKIP ${skip}")
        if (ownSession) {
            File sessFile = new File(root, 'SUITE_SESSION.json')
            Map sess = readJson(sessFile) ?: [:]
            sess.status = 'COMPLETED'
            sess.finishedAt = nowStr()
            writeJson(sessFile, sess)
            refreshLiveHtml()
            new File(root, 'ACTIVE_RUN.lock').delete()
        } else {
            refreshLiveHtml()
        }

        KeywordUtil.logInfo("================ TONG KET ${suiteName}: Tong ${results.size()} | PASS ${pass} | FAIL ${fail} | SKIP ${skip} ================")
        results.each { KeywordUtil.logInfo("${it[0]} | ${it[2]} | ${it[1]}${it[3] ? ' | ' + it[3] : ''}") }
        KeywordUtil.logInfo("CSV Report: ${csv.absolutePath}")
        KeywordUtil.logInfo("Live HTML Report: ${new File(root, 'LIVE_REPORT.html').absolutePath}")

        if (failOnError && fail > 0) {
            KeywordUtil.markFailed("[${suiteName}] Co ${fail}/${results.size()} test case FAIL. Xem HTML tai: ${new File(root, 'LIVE_REPORT.html').absolutePath}")
        }
    }
}
