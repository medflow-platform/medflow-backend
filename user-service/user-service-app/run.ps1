Get-Content .env | ForEach-Object {
  if ($_ -match "^\s*#") { return }  # ignore comments
  if ($_ -match "^(.*?)=(.*)$") {
    $name = $matches[1].Trim()
    $value = $matches[2].Trim()
    [System.Environment]::SetEnvironmentVariable($name, $value, "Process")
    Write-Host "Setting $name"
  }
}
mvn clean
mvn spring-boot:run
