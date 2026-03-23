Get-Content .env | ForEach-Object {
  if ($_ -match "^(.*?)=(.*)$") {
    $name = $matches[1].Trim()
    $value = $matches[2].Trim()
    [System.Environment]::SetEnvironmentVariable($name, $value, [System.EnvironmentVariableTarget]::Process)
    Write-Host "Setting $name"
  }
}
mvn clean
mvn spring-boot:run
