# Mentify Phase 4 verification helper (Windows PowerShell).
# Run from the project root (the folder that contains pom.xml) while the application is STOPPED:
#   powershell -ExecutionPolicy Bypass -File scripts\verify-phase4.ps1
# It runs "mvn clean verify", saves the full output to verify-build.log and a short summary to verify-summary.txt.
# Paste the contents of verify-summary.txt (and, if something failed, the named surefire report) into the chat.

$log = "verify-build.log"
$summary = "verify-summary.txt"

"== mvn -v ==" | Tee-Object -FilePath $log
mvn -v 2>&1 | Tee-Object -FilePath $log -Append

"== mvn clean verify ==" | Tee-Object -FilePath $log -Append
mvn clean verify 2>&1 | Tee-Object -FilePath $log -Append

"== BUILD RESULT ==" | Out-File $summary -Encoding utf8
Select-String -Path $log -Pattern "Tests run:|BUILD SUCCESS|BUILD FAILURE|COMPILATION ERROR" |
    Select-Object -Last 40 | ForEach-Object { $_.Line } | Out-File $summary -Append -Encoding utf8

"" | Out-File $summary -Append -Encoding utf8
"== FIRST ERRORS ==" | Out-File $summary -Append -Encoding utf8
Select-String -Path $log -Pattern "\[ERROR\]" |
    Select-Object -First 25 | ForEach-Object { $_.Line } | Out-File $summary -Append -Encoding utf8

"" | Out-File $summary -Append -Encoding utf8
"== SUREFIRE REPORTS WITH FAILURES/ERRORS ==" | Out-File $summary -Append -Encoding utf8
if (Test-Path "target\surefire-reports") {
    Get-ChildItem "target\surefire-reports\*.txt" | Select-String -Pattern "FAILURE!|ERROR!" -List |
        ForEach-Object { $_.Path } | Out-File $summary -Append -Encoding utf8
}

"" | Out-File $summary -Append -Encoding utf8
"== WAR ==" | Out-File $summary -Append -Encoding utf8
if (Test-Path "target\mentify.war") {
    "target\mentify.war exists, $((Get-Item 'target\mentify.war').Length) bytes" | Out-File $summary -Append -Encoding utf8
} else {
    "target\mentify.war is MISSING" | Out-File $summary -Append -Encoding utf8
}

Get-Content $summary
