[CmdletBinding()]
param(
    [string]$BaseUrl = "http://localhost:8081",
    [string]$Database = "glocery_inventory_db",
    [string]$DbUser = "root",
    [string]$DbPassword = "",
    [string]$MysqlBinDir = ""
)

# End-to-end test/demo for the Grocery Inventory System.
# Run the application first, then execute this script.
# It assumes a clean demo database (no products or sales) and cleans up after itself.

$ErrorActionPreference = "Stop"

function Resolve-MysqlBin {
    $candidates = @(
        "C:\Program Files\MySQL\MySQL Server 8.0\bin",
        "C:\Program Files\MySQL\MySQL Server 8.4\bin",
        "C:\Program Files\MySQL\MySQL Server 9.0\bin",
        "C:\Program Files\MariaDB 10.4\bin",
        "C:\Program Files\MariaDB 10.5\bin",
        "C:\Program Files\MariaDB 10.6\bin",
        "C:\Program Files\MariaDB 11.4\bin",
        "C:\xampp\mysql\bin"
    )
    foreach ($dir in $candidates) {
        if (Test-Path (Join-Path $dir "mysql.exe")) { return $dir }
    }
    $cmd = Get-Command mysql.exe -ErrorAction SilentlyContinue
    if ($cmd) { return (Split-Path -Parent $cmd.Source) }
    throw "mysql.exe was not found. Install MySQL Server or pass -MysqlBinDir."
}

if (-not $MysqlBinDir) { $MysqlBinDir = Resolve-MysqlBin }
$script:MysqlExe = Join-Path $MysqlBinDir "mysql.exe"
$script:DbUser = $DbUser
$script:DbPassword = $DbPassword
$script:Database = $Database
$script:BaseUrl = $BaseUrl.TrimEnd('/')

$ts = Get-Date -Format "yyyyMMddHHmmss"
$script:s = $null
$results = New-Object System.Collections.ArrayList

function Check($name, $ok, $detail) {
    $status = if ($ok) { "PASS" } else { "FAIL" }
    [void]$results.Add([pscustomobject]@{ Name = $name; Status = $status; Detail = $detail })
    Write-Output "$status | $name | $detail"
}

function Db($sql) {
    $arguments = @("--user=$script:DbUser", "--batch", "--skip-column-names")
    if ($script:DbPassword) { $arguments += "--password=$script:DbPassword" }
    $arguments += @("-e", $sql, $script:Database)
    $out = & $script:MysqlExe @arguments 2>$null
    return (($out | Out-String).Trim())
}

function DbExec($sql) {
    $arguments = @("--user=$script:DbUser")
    if ($script:DbPassword) { $arguments += "--password=$script:DbPassword" }
    $arguments += @("-e", $sql, $script:Database)
    & $script:MysqlExe @arguments 2>$null | Out-Null
}

function Has($html, $text) { return ([string]$html).Contains($text) }

function Invoke-Safe($method, $url, $body) {
    try {
        if ($method -eq "GET") {
            $r = Invoke-WebRequest -Uri $url -WebSession $script:s -UseBasicParsing
        } else {
            $r = Invoke-WebRequest -Uri $url -Method Post -Body $body -WebSession $script:s -UseBasicParsing
        }
        return [pscustomobject]@{ Status = [int]$r.StatusCode; Content = [string]$r.Content }
    } catch {
        $resp = $_.Exception.Response
        if ($resp -ne $null) {
            try {
                $sr = New-Object System.IO.StreamReader($resp.GetResponseStream())
                $t = $sr.ReadToEnd()
                $sr.Close()
            } catch { $t = "" }
            return [pscustomobject]@{ Status = [int]$resp.StatusCode; Content = $t }
        }
        return [pscustomobject]@{ Status = 0; Content = $_.Exception.Message }
    }
}

function Register-Json($obj) {
    try {
        $r = Invoke-WebRequest -Uri "$script:BaseUrl/api/auth/register" -Method Post -ContentType "application/json" -Body ($obj | ConvertTo-Json) -UseBasicParsing
        return [pscustomobject]@{ Status = [int]$r.StatusCode; Content = [string]$r.Content }
    } catch {
        $resp = $_.Exception.Response
        if ($resp -ne $null) {
            try {
                $sr = New-Object System.IO.StreamReader($resp.GetResponseStream())
                $t = $sr.ReadToEnd()
                $sr.Close()
            } catch { $t = "" }
            return [pscustomobject]@{ Status = [int]$resp.StatusCode; Content = $t }
        }
        return [pscustomobject]@{ Status = 0; Content = $_.Exception.Message }
    }
}

function Get-Csrf($html) {
    $m = [regex]::Match([string]$html, 'name="_csrf"[^>]*value="([^"]+)"')
    if ($m.Success) { return $m.Groups[1].Value }
    return ""
}

function Login($u, $p) {
    $script:s = New-Object Microsoft.PowerShell.Commands.WebRequestSession
    $pg = Invoke-Safe "GET" "$script:BaseUrl/login" $null
    $tok = Get-Csrf $pg.Content
    return Invoke-Safe "POST" "$script:BaseUrl/login" @{ username = $u; password = $p; _csrf = $tok }
}

function PageGet($path) { return Invoke-Safe "GET" "$script:BaseUrl$path" $null }
function PageToken($path) { return Get-Csrf (PageGet $path).Content }

$notifMax = [long](Db "SELECT COALESCE(MAX(id),0) FROM notifications")
$usersBase = [long](Db "SELECT COUNT(*) FROM users")
$staffUser = "qa25_staff_$ts"
$staffEmail = "$staffUser@example.com"
$catName = "QA Cat $ts"
$catRenamed = "QA Cat $ts Renamed"
$supName = "QA Supplier $ts"
$prodName = "QA Product $ts"
$prodSku = "QA-SKU-$ts"
$tmpSku = "QA-TMP-$ts"
$expBatch = "QA-EXP-$ts"
$today = Get-Date
$dateNear = $today.AddDays(10).ToString("yyyy-MM-dd")
$dateFar = $today.AddDays(200).ToString("yyyy-MM-dd")
$datePast = $today.AddDays(-2).ToString("yyyy-MM-dd")

Write-Output "=== 1. AUTHENTICATION ==="
$bad = Login "admin" "WrongPass1"
Check "invalid login rejected" (Has $bad.Content "Invalid username or password!") "status $($bad.Status)"

$admin = Login "admin" "Admin@123"
Check "admin login" (Has $admin.Content "Welcome,") "status $($admin.Status)"

$tok = Get-Csrf $admin.Content
$logout = Invoke-Safe "POST" "$script:BaseUrl/logout" @{ _csrf = $tok }
Check "logout returns login page" ((Has $logout.Content 'name="username"') -and (-not (Has $logout.Content "Welcome,"))) "status $($logout.Status)"
$afterLogout = PageGet "/dashboard"
Check "dashboard blocked after logout" ((Has $afterLogout.Content 'name="username"') -and (-not (Has $afterLogout.Content "Welcome,"))) "status $($afterLogout.Status)"

Write-Output "=== 2. REGISTRATION ==="
$reg = Register-Json @{ fullName = "QA Staff $ts"; username = $staffUser; email = $staffEmail; password = "Staffpass123" }
Check "valid registration" ($reg.Status -eq 201 -and (Has $reg.Content "Registration successful")) "status $($reg.Status)"
if ((Db "SELECT id FROM users WHERE username='$staffUser'") -eq "") {
    Register-Json @{ fullName = "QA Staff $ts"; username = $staffUser; email = $staffEmail; password = "Staffpass123" } | Out-Null
}
$staffId = Db "SELECT id FROM users WHERE username='$staffUser'"
Check "registration created STAFF user" ($staffId -ne "" -and (Db "SELECT role FROM users WHERE id=$staffId") -eq "STAFF") "id=$staffId"

$dupU = Register-Json @{ fullName = "Dup"; username = $staffUser; email = "other_$staffEmail"; password = "Staffpass123" }
Check "duplicate username rejected" ($dupU.Status -eq 400 -and (Has $dupU.Content "Username already exists")) "status $($dupU.Status) $($dupU.Content)"
$dupE = Register-Json @{ fullName = "Dup"; username = "qa25_other_$ts"; email = $staffEmail; password = "Staffpass123" }
Check "duplicate email rejected" ($dupE.Status -eq 400 -and (Has $dupE.Content "Email already exists")) "status $($dupE.Status) $($dupE.Content)"
$weak = Register-Json @{ fullName = "Weak"; username = "qa25_weak_$ts"; email = "qa25_weak_$ts@example.com"; password = "abcdefgh" }
Check "weak registration password rejected" ($weak.Status -eq 400 -and (Has $weak.Content "letter and one number")) "status $($weak.Status) $($weak.Content)"
$badMail = Register-Json @{ fullName = "Bad Mail"; username = "qa25_mail_$ts"; email = "not-an-email"; password = "Goodpass123" }
Check "invalid registration email rejected" ($badMail.Status -eq 400 -and (Has $badMail.Content "valid email")) "status $($badMail.Status) $($badMail.Content)"

$staffLogin = Login $staffUser "Staffpass123"
Check "new staff login" ((Has $staffLogin.Content "Welcome,") -and (Has $staffLogin.Content "STAFF")) "status $($staffLogin.Status)"
$staffLogout = Invoke-Safe "POST" "$script:BaseUrl/logout" @{ _csrf = (Get-Csrf $staffLogin.Content) }
Check "staff logout" (Has $staffLogout.Content 'name="username"') "status $($staffLogout.Status)"

Write-Output "=== 3. CRUD ==="
$admin = Login "admin" "Admin@123"
$tok = PageToken "/categories"
$r = Invoke-Safe "POST" "$script:BaseUrl/categories" @{ name = $catName; description = "created by E2E"; status = "ACTIVE"; _csrf = $tok }
$catId = Db "SELECT id FROM categories WHERE name='$catName'"
Check "category created" ($catId -ne "" -and (Has (PageGet "/categories").Content $catName)) "id=$catId status $($r.Status)"

$r = Invoke-Safe "POST" "$script:BaseUrl/categories" @{ name = $catName; description = "dup"; status = "ACTIVE"; _csrf = $tok }
Check "duplicate category rejected" (Has $r.Content "Category name already exists") "status $($r.Status)"

$tok = PageToken "/categories"
$r = Invoke-Safe "POST" "$script:BaseUrl/categories/$catId/update" @{ name = $catRenamed; description = "updated by E2E"; status = "ACTIVE"; _csrf = $tok }
Check "category updated" (Has (PageGet "/categories").Content $catRenamed) "status $($r.Status)"

$tok = PageToken "/suppliers"
$r = Invoke-Safe "POST" "$script:BaseUrl/suppliers" @{ name = $supName; contactPerson = "QA Contact"; phone = "+255700111222"; email = "supplier_$ts@example.com"; address = "QA Street"; status = "ACTIVE"; _csrf = $tok }
$supId = Db "SELECT id FROM suppliers WHERE name='$supName'"
Check "supplier created" ($supId -ne "" -and (Has (PageGet "/suppliers").Content $supName)) "id=$supId status $($r.Status)"

$tok = PageToken "/products"
$r = Invoke-Safe "POST" "$script:BaseUrl/products" @{ name = $prodName; sku = $prodSku; barcode = "BC-$ts"; categoryId = $catId; price = "12.50"; status = "ACTIVE"; _csrf = $tok }
$pid1 = Db "SELECT id FROM products WHERE sku='$prodSku'"
Check "product created" ($pid1 -ne "" -and (Has (PageGet "/products").Content $prodName)) "id=$pid1 status $($r.Status)"

$r = Invoke-Safe "POST" "$script:BaseUrl/products" @{ name = "Dup $ts"; sku = $prodSku; barcode = ""; categoryId = $catId; price = "1.00"; status = "ACTIVE"; _csrf = $tok }
Check "duplicate SKU rejected" (Has $r.Content "Product SKU already exists") "status $($r.Status)"

$tok = PageToken "/products"
$r = Invoke-Safe "POST" "$script:BaseUrl/products/$pid1/update" @{ name = $prodName; sku = $prodSku; barcode = "BC-$ts"; categoryId = $catId; price = "15.00"; status = "ACTIVE"; _csrf = $tok }
Check "product price updated" ((Db "SELECT price FROM products WHERE id=$pid1") -eq "15.00") "price=$(Db "SELECT price FROM products WHERE id=$pid1") status $($r.Status)"

$tok = PageToken "/products"
$r = Invoke-Safe "POST" "$script:BaseUrl/products" @{ name = "QA Temp Product $ts"; sku = $tmpSku; barcode = ""; categoryId = $catId; price = "1.00"; status = "ACTIVE"; _csrf = $tok }
$tmpPid = Db "SELECT id FROM products WHERE sku='$tmpSku'"
$tok = PageToken "/products"
$r = Invoke-Safe "POST" "$script:BaseUrl/products/$tmpPid/delete" @{ _csrf = $tok }
Check "product delete works when unused" ((Db "SELECT COUNT(*) FROM products WHERE id=$tmpPid") -eq "0") "id=$tmpPid status $($r.Status)"

$tok = PageToken "/suppliers"
$r = Invoke-Safe "POST" "$script:BaseUrl/suppliers" @{ name = "QA Temp Sup $ts"; contactPerson = ""; phone = ""; email = ""; address = ""; status = "ACTIVE"; _csrf = $tok }
$tmpSid = Db "SELECT id FROM suppliers WHERE name='QA Temp Sup $ts'"
$tok = PageToken "/suppliers"
$r = Invoke-Safe "POST" "$script:BaseUrl/suppliers/$tmpSid/delete" @{ _csrf = $tok }
Check "supplier delete works when unused" ((Db "SELECT COUNT(*) FROM suppliers WHERE id=$tmpSid") -eq "0") "id=$tmpSid status $($r.Status)"

$tok = PageToken "/categories"
$r = Invoke-Safe "POST" "$script:BaseUrl/categories/$catId/delete" @{ _csrf = $tok }
Check "category delete blocked when in use" (Has $r.Content "Cannot delete category") "status $($r.Status)"

Write-Output "=== 4. STOCK & EXPIRATION ==="
$tok = PageToken "/stock"
$r = Invoke-Safe "POST" "$script:BaseUrl/stock/receive" @{ productId = $pid1; supplierId = $supId; quantityReceived = "20"; purchasePrice = "8.00"; expirationDate = $dateNear; note = "batch near"; _csrf = $tok }
Check "receive batch 1" ((Db "SELECT stock_quantity FROM products WHERE id=$pid1") -eq "20") "stock=$(Db "SELECT stock_quantity FROM products WHERE id=$pid1") status $($r.Status)"

$tok = PageToken "/stock"
$r = Invoke-Safe "POST" "$script:BaseUrl/stock/receive" @{ productId = $pid1; supplierId = $supId; quantityReceived = "30"; purchasePrice = "6.00"; expirationDate = $dateFar; note = "batch far"; _csrf = $tok }
Check "receive batch 2" ((Db "SELECT stock_quantity FROM products WHERE id=$pid1") -eq "50") "stock=$(Db "SELECT stock_quantity FROM products WHERE id=$pid1") status $($r.Status)"

$tok = PageToken "/stock"
$r = Invoke-Safe "POST" "$script:BaseUrl/stock/receive" @{ productId = $pid1; supplierId = $supId; quantityReceived = "1"; purchasePrice = "5.00"; expirationDate = $datePast; note = "past"; _csrf = $tok }
Check "past expiration rejected" (Has $r.Content "Expiration date cannot be in the past") "status $($r.Status)"

$tok = PageToken "/stock"
$r = Invoke-Safe "POST" "$script:BaseUrl/stock/receive" @{ productId = $pid1; supplierId = $supId; quantityReceived = "1"; purchasePrice = "-5"; expirationDate = $dateFar; note = "neg"; _csrf = $tok }
Check "negative purchase price rejected" (Has $r.Content "Purchase price cannot be negative") "status $($r.Status)"

$tok = PageToken "/stock"
$r = Invoke-Safe "POST" "$script:BaseUrl/stock/receive" @{ productId = $pid1; supplierId = $supId; quantityReceived = "0"; purchasePrice = "5.00"; expirationDate = $dateFar; note = "zero"; _csrf = $tok }
Check "zero quantity rejected" (Has $r.Content "Quantity received must be greater than 0") "status $($r.Status)"

$inv = PageGet "/inventory-reports"
Check "stock units calculation (50)" (Has $inv.Content ">50<") "status $($inv.Status)"
Check "stock cost value 340.00" (Has $inv.Content "340.00") "status $($inv.Status)"
Check "stock selling value 750.00" (Has $inv.Content "750.00") "status $($inv.Status)"
Check "near-expiry batch tracked" ((Db "SELECT COUNT(*) FROM stock_batches WHERE product_id=$pid1 AND expiration_date IS NOT NULL") -eq "2") "batches=$(Db "SELECT COUNT(*) FROM stock_batches WHERE product_id=$pid1")"

DbExec "INSERT INTO stock_batches (batch_code, product_id, supplier_id, quantity_received, quantity_remaining, purchase_price, received_at, expiration_date, note) VALUES ('$expBatch', $pid1, $supId, 5, 5, 4.00, NOW(), DATE_SUB(CURDATE(), INTERVAL 2 DAY), 'expired test')"
DbExec "UPDATE products SET stock_quantity = stock_quantity + 5 WHERE id=$pid1"
$inv = PageGet "/inventory-reports"
Check "expired batch tracked" ((Has $inv.Content $expBatch) -and (Has $inv.Content "1 batches")) "status $($inv.Status)"
Check "notification for expired batch" ((Has (PageGet "/notifications").Content $expBatch)) "status 200"

DbExec "DELETE FROM stock_batches WHERE batch_code='$expBatch'"
DbExec "UPDATE products SET stock_quantity = stock_quantity - 5 WHERE id=$pid1"
Check "expired test data removed" ((Db "SELECT stock_quantity FROM products WHERE id=$pid1") -eq "50") "stock=$(Db "SELECT stock_quantity FROM products WHERE id=$pid1")"

Write-Output "=== 5. SALES & REPORTS ==="
$tok = PageToken "/sales"
$r = Invoke-Safe "POST" "$script:BaseUrl/sales" @{ productId = $pid1; quantity = "8"; paymentMethod = "CARD"; note = "sale one"; _csrf = $tok }
Check "sale 1 completed (120.00)" ((Db "SELECT COUNT(*) FROM sales WHERE product_id=$pid1") -eq "1" -and (Db "SELECT total_price FROM sales WHERE product_id=$pid1 ORDER BY id LIMIT 1") -eq "120.00") "status $($r.Status)"
Check "stock decreased to 42" ((Db "SELECT stock_quantity FROM products WHERE id=$pid1") -eq "42") "stock=$(Db "SELECT stock_quantity FROM products WHERE id=$pid1")"

$tok = PageToken "/sales"
$r = Invoke-Safe "POST" "$script:BaseUrl/sales" @{ productId = $pid1; quantity = "15"; paymentMethod = "CASH"; note = "sale two"; _csrf = $tok }
Check "sale 2 completed (225.00)" ((Db "SELECT COUNT(*) FROM sales WHERE product_id=$pid1") -eq "2" -and (Db "SELECT SUM(total_price) FROM sales WHERE product_id=$pid1") -eq "345.00") "status $($r.Status)"
Check "stock decreased to 27" ((Db "SELECT stock_quantity FROM products WHERE id=$pid1") -eq "27") "stock=$(Db "SELECT stock_quantity FROM products WHERE id=$pid1")"
Check "FEFO consumed near-expiry batch first" ((Db "SELECT quantity_remaining FROM stock_batches WHERE product_id=$pid1 AND expiration_date='$dateNear'") -eq "0") "near_remaining=$(Db "SELECT quantity_remaining FROM stock_batches WHERE product_id=$pid1 AND expiration_date='$dateNear'")"
Check "FEFO then consumed far batch" ((Db "SELECT quantity_remaining FROM stock_batches WHERE product_id=$pid1 AND expiration_date='$dateFar'") -eq "27") "far_remaining=$(Db "SELECT quantity_remaining FROM stock_batches WHERE product_id=$pid1 AND expiration_date='$dateFar'")"

$salesPage = PageGet "/sales"
Check "sales page revenue 345.00" (Has $salesPage.Content "345.00") "status $($salesPage.Status)"
Check "sales page units 23" (Has $salesPage.Content ">23<") "status $($salesPage.Status)"
Check "sales page today counts" ((Has $salesPage.Content ">2<") -and (Has $salesPage.Content "345.00")) "status $($salesPage.Status)"

$reports = PageGet "/reports"
Check "reports total revenue 345.00" (Has $reports.Content "345.00") "status $($reports.Status)"
Check "reports best seller product" ((Has $reports.Content $prodName) -and (Has $reports.Content $prodSku)) "status $($reports.Status)"
Check "reports/daily rows present" ((Has $reports.Content "Daily") -or (Has $reports.Content "Today") -or (Has $reports.Content "Date")) "status $($reports.Status)"

$dash = PageGet "/dashboard"
Check "dashboard today revenue 345.00" (Has $dash.Content "345.00") "status $($dash.Status)"
Check "dashboard units sold 23" (Has $dash.Content ">23<") "status $($dash.Status)"
Check "dashboard inventory value 162.00" (Has $dash.Content "162.00") "status $($dash.Status)"
Check "dashboard selling value 405.00" (Has $dash.Content "405.00") "status $($dash.Status)"

$tok = PageToken "/sales"
$r = Invoke-Safe "POST" "$script:BaseUrl/sales" @{ productId = $pid1; quantity = "100"; paymentMethod = "CASH"; note = "too many"; _csrf = $tok }
Check "oversell blocked" (Has $r.Content "Not enough stock. Available: 27") "status $($r.Status)"
Check "oversell did not create sale" ((Db "SELECT COUNT(*) FROM sales WHERE product_id=$pid1") -eq "2") "sales=$(Db "SELECT COUNT(*) FROM sales WHERE product_id=$pid1")"

$tok = PageToken "/sales"
$r = Invoke-Safe "POST" "$script:BaseUrl/sales" @{ productId = $pid1; quantity = "0"; paymentMethod = "CASH"; note = "zero"; _csrf = $tok }
Check "zero quantity sale blocked" (Has $r.Content "Quantity must be greater than 0") "status $($r.Status)"

$tok = PageToken "/sales"
$r = Invoke-Safe "POST" "$script:BaseUrl/sales" @{ productId = $pid1; quantity = "18"; paymentMethod = "MOBILE"; note = "low stock"; _csrf = $tok }
Check "low-stock sale completed" ((Db "SELECT stock_quantity FROM products WHERE id=$pid1") -eq "9") "stock=$(Db "SELECT stock_quantity FROM products WHERE id=$pid1")"
$notifs = PageGet "/notifications"
Check "low-stock notification created" (Has $notifs.Content "Low stock: $prodName") "status $($notifs.Status)"
Check "dashboard low-stock count updated" ((Has (PageGet "/dashboard").Content "Low Stock") -and ((Db "SELECT COUNT(*) FROM products WHERE id=$pid1 AND stock_quantity <= 10") -eq "1")) "status 200"

Write-Output "=== 6. DELETE GUARDS ==="
$tok = PageToken "/products"
$r = Invoke-Safe "POST" "$script:BaseUrl/products/$pid1/delete" @{ _csrf = $tok }
Check "product delete blocked with history" (Has $r.Content "Cannot delete product: it has stock or sales history") "status $($r.Status)"
$tok = PageToken "/suppliers"
$r = Invoke-Safe "POST" "$script:BaseUrl/suppliers/$supId/delete" @{ _csrf = $tok }
Check "supplier delete blocked with batches" (Has $r.Content "Cannot delete supplier: it has stock batches") "status $($r.Status)"

Write-Output "=== 7. CLEANUP ==="
DbExec "DELETE FROM notifications WHERE id > $notifMax"
DbExec "DELETE FROM sales WHERE product_id IN (SELECT id FROM products WHERE sku LIKE 'QA-%')"
DbExec "DELETE FROM stock_movements WHERE product_id IN (SELECT id FROM products WHERE sku LIKE 'QA-%')"
DbExec "DELETE FROM stock_batches WHERE product_id IN (SELECT id FROM products WHERE sku LIKE 'QA-%') OR batch_code LIKE 'QA-EXP-%'"
DbExec "DELETE FROM products WHERE sku LIKE 'QA-%'"
DbExec "DELETE FROM categories WHERE name LIKE 'QA Cat %'"
DbExec "DELETE FROM suppliers WHERE name LIKE 'QA Supplier %' OR name LIKE 'QA Temp Sup %'"
DbExec "DELETE FROM users WHERE username LIKE 'qa25_%'"

$remaining = @{
    users = Db "SELECT COUNT(*) FROM users"
    categories = Db "SELECT COUNT(*) FROM categories"
    suppliers = Db "SELECT COUNT(*) FROM suppliers"
    products = Db "SELECT COUNT(*) FROM products"
    batches = Db "SELECT COUNT(*) FROM stock_batches"
    movements = Db "SELECT COUNT(*) FROM stock_movements"
    sales = Db "SELECT COUNT(*) FROM sales"
    notifications = Db "SELECT COUNT(*) FROM notifications"
}
Check "cleanup: no products" ($remaining.products -eq "0") "products=$($remaining.products)"
Check "cleanup: no suppliers" ($remaining.suppliers -eq "0") "suppliers=$($remaining.suppliers)"
Check "cleanup: no test sales" ($remaining.sales -eq "0") "sales=$($remaining.sales)"
Check "cleanup: users restored" ($remaining.users -eq "$usersBase") "users=$($remaining.users) baseline=$usersBase"
Check "cleanup: notifications cleared" ([long]$remaining.notifications -le $notifMax) "notifications=$($remaining.notifications)"

Write-Output ""
$failed = @($results | Where-Object { $_.Status -eq "FAIL" })
Write-Output "TOTAL=$($results.Count) PASSED=$($results.Count - $failed.Count) FAILED=$($failed.Count)"
if ($failed.Count -gt 0) {
    Write-Output "FAILED_TESTS:"
    $failed | ForEach-Object { Write-Output " - $($_.Name): $($_.Detail)" }
    exit 1
}
exit 0
