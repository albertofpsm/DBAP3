$token = "CrMtQJCGX2wV2CyXMAkAyrbn1A2d0NVz2bvZFXS_ZT4"
$h = @{ Authorization = "Bearer $token"; Accept = "application/json" }
$base = "http://orca.ugr.es:8080/api/v1"

# LISTA
$r = Invoke-RestMethod -Uri "$base/challenges" -Headers $h
    $r.challenges | Format-List *

$d = Invoke-RestMethod -Uri "$base/challenges/20" -Headers $h
	$d | ConvertTo-Json -Depth 20