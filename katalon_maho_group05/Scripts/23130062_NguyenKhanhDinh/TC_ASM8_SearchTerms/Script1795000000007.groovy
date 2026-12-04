import maho.MahoHelper
import org.openqa.selenium.*
import org.openqa.selenium.support.ui.Select

/**
 * 23130062 - Nguyen Khanh Dinh - ASM8 (CN2)
 * Module: Catalog > Search Terms (TC01 .. TC30) = 30 TCs
 */
MahoHelper h = new MahoHelper('23130062_Dinh_SearchTerms')
def drv = { h.drv() }

String GRID = '#catalog_search_grid'
String TABLE = '#catalog_search_grid_table'

def gridRows = { -> drv().findElements(By.cssSelector("${TABLE} tbody tr")) }
def queryInput = { -> h.must(By.cssSelector('input[name="query_text"]'), 'Search Query input') }
def gridQueryFilter = { -> h.must(By.cssSelector("${GRID} input[name='search_query']"), 'Grid Search Query filter') }

def openSearchTerms = {
    h.goToMenu('Catalog', 'Search Terms')
    h.expectText('^\\s*Search\\s*$', 10)
    MahoHelper.check(gridRows().size() > 0, 'Grid Search Terms khong co du lieu')
}

def openAddSearch = {
    h.clickHeaderBtn('^\\s*Add\\s*$', 8)
    h.expectText('New Search', 10)
}

def createTerm = { String query, Map opts = [:] ->
    openAddSearch()
    h.fillEl(queryInput(), query)
    h.selectFirstNonEmpty(h.must(By.cssSelector('select[name="store_id"]'), 'Store select'))
    if (opts.synonym) h.fillEl(h.must(By.cssSelector('input[name="synonym_for"]'), 'Synonym'), opts.synonym as String)
    if (opts.redirect) h.fillEl(h.must(By.cssSelector('input[name="redirect"]'), 'Redirect'), opts.redirect as String)
    if (opts.display) h.selectByLabel(h.must(By.cssSelector('select[name="display_in_terms"]'), 'Display in Terms'), opts.display as String)
    h.clickHeaderBtn('^\\s*Save\\s*$', 8)
    h.expectSaved(15)
}

def findInGrid = { String query ->
    h.fillEl(gridQueryFilter(), query)
    h.clickSearchBtn(GRID)
    MahoHelper.check(gridRows()[0].getText().contains(query), "Khong tim thay '${query}' trong grid")
}

def openEditFirstRow = {
    WebElement editLink = gridRows()[0].findElement(By.xpath(".//a[normalize-space(.)='Edit']"))
    h.clickEl(editLink)
    h.expectText('Edit Search', 10)
}

def colTexts = { int colIdx1Based ->
    return drv().findElements(By.cssSelector("${TABLE} tbody tr td:nth-child(${colIdx1Based})")).collect { (it.getText() ?: '').trim() }
}

h.openAndLogin()
try {
    h.runTC('TC01', 'Hien thi dung tieu de va nut Add', {
        openSearchTerms()
        h.expectText('Search', 6)
        h.mustHeaderBtn('^\\s*Add\\s*$', 6)
    })

    h.runTC('TC02', 'Grid hien thi du cac cot', {
        openSearchTerms()
        String head = h.must(By.cssSelector("${TABLE} thead"), 'Table thead').getText()
        for (String col : ['ID', 'Search Query', 'Store', 'Results', 'Number of Uses', 'Synonym For', 'Redirect', 'Display in Suggested Terms', 'Action']) {
            MahoHelper.check(head.contains(col), "Thieu cot ${col}")
        }
    })

    h.runTC('TC03', 'Grid co du lieu va hien thi tong so items', {
        openSearchTerms()
        String pager = h.must(By.cssSelector("${GRID} td.pager"), 'Pager').getText()
        MahoHelper.check((pager =~ /\d+\s+items/).find() && gridRows().size() > 0, 'Khong co items trong grid')
    })

    h.runTC('TC04', 'Mac dinh 20 dong moi trang', {
        openSearchTerms()
        MahoHelper.check(h.must(By.cssSelector("${GRID} select[name='limit']"), 'Limit').getAttribute('value') == '20', 'Limit khong phai 20')
        MahoHelper.check(gridRows().size() <= 20, 'So dong vuot qua 20')
    })

    h.runTC('TC05', 'Doi so dong moi trang sang 50', {
        openSearchTerms()
        h.selectByValue(h.must(By.cssSelector("${GRID} select[name='limit']"), 'Limit'), '50')
        h.waitIdle(6000)
        int cnt = gridRows().size()
        MahoHelper.check(cnt > 20 && cnt <= 50, "So dong sau khi doi limit=50: ${cnt}")
    })

    h.runTC('TC06', 'Phan trang: sang trang 2', {
        openSearchTerms()
        WebElement pInput = h.must(By.cssSelector("${GRID} input[name='page']"), 'Page input')
        h.fillEl(pInput, '2')
        pInput.sendKeys(Keys.ENTER)
        h.waitIdle(6000)
        MahoHelper.check(h.must(By.cssSelector("${GRID} input[name='page']"), 'Page input').getAttribute('value') == '2', 'Khong sang trang 2')
    })

    h.runTC('TC07', 'Loc theo Search Query', {
        openSearchTerms()
        h.fillEl(gridQueryFilter(), 'serum')
        h.clickSearchBtn(GRID)
        MahoHelper.check(gridRows()[0].getText().toLowerCase().contains('serum'), 'Khong chua serum')
    })

    h.runTC('TC08', 'Loc khong co ket qua', {
        openSearchTerms()
        h.fillEl(gridQueryFilter(), 'zzz_khong_ton_tai_123')
        h.clickSearchBtn(GRID)
        WebElement empty = h.must(By.cssSelector("${TABLE} td.empty-text"), 'Empty row')
        MahoHelper.check(empty.getText().toLowerCase().contains('no records found'), 'Khong hien No records found')
        MahoHelper.check(h.must(By.cssSelector("${GRID} td.pager"), 'Pager').getText().contains('0 items'), 'Pager khong hien 0 items')
    })

    h.runTC('TC09', 'Reset Filter xoa bo loc', {
        openSearchTerms()
        h.fillEl(gridQueryFilter(), 'abc_filter')
        h.clickSearchBtn(GRID)
        h.resetFilterIfPresent(GRID)
        MahoHelper.check((gridQueryFilter().getAttribute('value') ?: '') == '', 'Filter khong rong sau Reset')
    })

    h.runTC('TC10', 'Sap xep theo cot ID dao chieu', {
        openSearchTerms()
        WebElement hdr = h.must(By.xpath("//*[@id='catalog_search_grid_table']//thead//*[normalize-space(.)='ID']"), 'ID header')
        h.clickEl(hdr); h.waitIdle(5000)
        List<Long> ids1 = colTexts(2).collect { Long.parseLong(it) }
        MahoHelper.check(ids1[0] > ids1[-1], "Lan 1 khong giam dan: ${ids1[0]} vs ${ids1[-1]}")
        hdr = h.must(By.xpath("//*[@id='catalog_search_grid_table']//thead//*[normalize-space(.)='ID']"), 'ID header')
        h.clickEl(hdr); h.waitIdle(5000)
        List<Long> ids2 = colTexts(2).collect { Long.parseLong(it) }
        MahoHelper.check(ids2[0] < ids2[-1], "Lan 2 khong tang dan: ${ids2[0]} vs ${ids2[-1]}")
    })

    h.runTC('TC11', 'Loc theo Display in Suggested Terms = Yes', {
        openSearchTerms()
        h.selectByLabel(h.must(By.cssSelector("${GRID} select[name='display_in_terms']"), 'display_in_terms'), 'Yes')
        h.clickSearchBtn(GRID)
        List<String> vals = colTexts(9)
        MahoHelper.check(!vals.isEmpty() && vals.every { it == 'Yes' }, 'Co dong khong phai Yes')
    })

    h.runTC('TC12', 'Moi dong co link Edit', {
        openSearchTerms()
        MahoHelper.check(gridRows()[0].findElement(By.xpath(".//a[normalize-space(.)='Edit']")).isDisplayed(), 'Khong thay link Edit')
    })

    h.runTC('TC13', 'Chon Visible roi None trong mass action', {
        openSearchTerms()
        h.clickEl(h.must(By.xpath("//*[@id='catalog_search_grid']//*[normalize-space(.)='Visible']"), 'Visible link'))
        MahoHelper.check((h.must(By.cssSelector(GRID), 'Grid').getText() =~ /\b[1-9]\d*\s+selected/).find(), 'Khong thay >0 selected')
        h.clickEl(h.must(By.xpath("//*[@id='catalog_search_grid']//*[normalize-space(.)='None']"), 'None link'))
        MahoHelper.check((h.must(By.cssSelector(GRID), 'Grid').getText() =~ /\b0\s+selected/).find(), 'Khong thay 0 selected')
    })

    h.runTC('TC14', 'Click Edit mo trang Edit Search', {
        openSearchTerms()
        openEditFirstRow()
    })

    h.runTC('TC15', 'Click Add mo form New Search voi du nut', {
        openSearchTerms(); openAddSearch()
        h.mustHeaderBtn('Back', 6)
        h.mustHeaderBtn('^\\s*Reset\\s*$', 6)
        h.mustHeaderBtn('^\\s*Save\\s*$', 6)
    })

    h.runTC('TC16', 'Form co du field va gia tri mac dinh', {
        openSearchTerms(); openAddSearch()
        queryInput()
        h.must(By.cssSelector('select[name="store_id"]'), 'store_id')
        h.must(By.cssSelector('input[name="synonym_for"]'), 'synonym_for')
        h.must(By.cssSelector('input[name="redirect"]'), 'redirect')
        MahoHelper.check(h.must(By.cssSelector('select[name="display_in_terms"]'), 'display_in_terms').getAttribute('value') == '0', 'Display mac dinh khong phai 0')
        h.expectText('ex\\. http://domain\\.com', 6)
    })

    h.runTC('TC17', 'Form New Search khong co Number of results va Number of Uses', {
        openSearchTerms(); openAddSearch()
        MahoHelper.check(drv().findElements(By.cssSelector('input[name="num_results"]')).isEmpty(), 'Van co num_results')
        MahoHelper.check(drv().findElements(By.cssSelector('input[name="popularity"]')).isEmpty(), 'Van co popularity')
    })

    h.runTC('TC18', 'Display in Suggested Terms co du Yes/No', {
        openSearchTerms(); openAddSearch()
        WebElement sel = h.must(By.cssSelector('select[name="display_in_terms"]'), 'display_in_terms')
        String t = sel.getText()
        MahoHelper.check(t.contains('Yes') && t.contains('No'), 'Thieu Yes/No')
        h.selectByLabel(sel, 'Yes')
        MahoHelper.check(sel.getAttribute('value') == '1', 'Khong chon duoc Yes')
    })

    h.runTC('TC19', 'Nut Back quay lai grid Search', {
        openSearchTerms(); openAddSearch()
        h.clickHeaderBtn('Back', 6)
        h.expectText('^\\s*Search\\s*$', 8)
    })

    h.runTC('TC20', 'Nut Reset xoa du lieu da nhap', {
        openSearchTerms(); openAddSearch()
        h.fillEl(queryInput(), 'du lieu tam')
        h.clickHeaderBtn('^\\s*Reset\\s*$', 6)
        h.waitIdle(6000)
        MahoHelper.check((queryInput().getAttribute('value') ?: '') == '', 'Reset khong xoa query')
    })

    h.runTC('TC21', 'Save khi de trong Search Query va Store -> bao required', {
        openSearchTerms(); openAddSearch()
        h.clickHeaderBtn('^\\s*Save\\s*$', 6)
        h.expectText('New Search', 6)
        MahoHelper.check(h.isBlocked('required'), 'Khong bao loi required')
    })

    h.runTC('TC22', 'Tao search term thanh cong voi du lieu hop le', {
        openSearchTerms()
        String q = "qa term ${MahoHelper.uid()}"
        createTerm(q)
        findInGrid(q)
    })

    h.runTC('TC23', 'Tao search term voi Synonym, Redirect va Suggested Terms', {
        openSearchTerms()
        String q = "qa full ${MahoHelper.uid()}"
        createTerm(q, [synonym: 'serum', redirect: 'https://example.com', display: 'Yes'])
        findInGrid(q)
        String r = gridRows()[0].getText()
        MahoHelper.check(r.contains('serum') && r.contains('https://example.com') && r.contains('Yes'), 'Thieu thong tin tren grid')
    })

    h.runTC('TC24', 'Tao search term trung Search Query cung Store -> bao loi', {
        openSearchTerms(); openAddSearch()
        h.fillEl(queryInput(), 'serum')
        h.selectFirstNonEmpty(h.must(By.cssSelector('select[name="store_id"]'), 'store_id'))
        h.clickHeaderBtn('^\\s*Save\\s*$', 6)
        h.expectText('already exists', 15)
    })

    h.runTC('TC25', 'Form Edit hien thi dung du lieu cua dong da chon', {
        openSearchTerms()
        String expected = gridRows()[0].findElement(By.cssSelector('td:nth-child(3)')).getText().trim()
        openEditFirstRow()
        MahoHelper.check(queryInput().getAttribute('value') == expected, "Query '${queryInput().getAttribute('value')}' khong khop '${expected}'")
    })

    h.runTC('TC26', 'Form Edit co them Number of results, Number of Uses va nut Delete', {
        openSearchTerms()
        openEditFirstRow()
        h.must(By.cssSelector('input[name="num_results"]'), 'num_results', 6)
        h.must(By.cssSelector('input[name="popularity"]'), 'popularity', 6)
        for (String b : ['Back', 'Reset', 'Delete', 'Save']) {
            h.mustHeaderBtn(b, 6)
        }
    })

    h.runTC('TC27', 'Sua search term do minh tao va luu thanh cong', {
        openSearchTerms()
        String q = "qa edit ${MahoHelper.uid()}"
        createTerm(q)
        findInGrid(q)
        openEditFirstRow()
        h.fillEl(h.must(By.cssSelector('input[name="synonym_for"]'), 'synonym_for'), 'balm')
        h.fillEl(h.must(By.cssSelector('input[name="popularity"]'), 'popularity'), '7')
        h.clickHeaderBtn('^\\s*Save\\s*$', 6)
        h.expectSaved(15)
        findInGrid(q)
        String r = gridRows()[0].getText()
        MahoHelper.check(r.contains('balm') && r.contains('7'), 'Du lieu sau sua khong khop')
    })

    h.runTC('TC28', 'Xoa Search Query o form Edit roi Save -> bao required', {
        openSearchTerms()
        openEditFirstRow()
        h.fillEl(queryInput(), '')
        h.clickHeaderBtn('^\\s*Save\\s*$', 6)
        h.expectText('Edit Search', 6)
        MahoHelper.check(h.isBlocked('required'), 'Khong bao loi required')
    })

    h.runTC('TC29', 'Reset o form Edit khoi phuc gia tri ban dau', {
        openSearchTerms()
        openEditFirstRow()
        String orig = queryInput().getAttribute('value')
        h.fillEl(queryInput(), 'gia tri tam')
        h.clickHeaderBtn('^\\s*Reset\\s*$', 6)
        h.waitIdle(6000)
        MahoHelper.check(queryInput().getAttribute('value') == orig, 'Reset khong khoi phuc gia tri goc')
    })

    h.runTC('TC30', 'Xoa search term do minh tao', {
        openSearchTerms()
        String q = "qa delete ${MahoHelper.uid()}"
        createTerm(q)
        findInGrid(q)
        openEditFirstRow()
        h.confirmAction({ h.clickHeaderBtn('Delete', 6) }, true)
        h.expectDeleted(15)
        h.fillEl(gridQueryFilter(), q)
        h.clickSearchBtn(GRID)
        WebElement empty = h.must(By.cssSelector("${TABLE} td.empty-text"), 'Empty text')
        MahoHelper.check(empty.getText().toLowerCase().contains('no records found'), 'Van con sau khi xoa')
    })
} finally {
    h.closeBrowserSafe()
    h.finishReport(true)
}

