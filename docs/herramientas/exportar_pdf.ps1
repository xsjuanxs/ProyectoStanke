# Exporta docs/ProyectoFinal_Stanke.docx a PDF con Microsoft Word.
# Uso (PowerShell, desde la raíz del repositorio):  .\docs\herramientas\exportar_pdf.ps1
$docx = Resolve-Path "$PSScriptRoot\..\ProyectoFinal_Stanke.docx"
$pdf  = [IO.Path]::ChangeExtension($docx, ".pdf")
$word = New-Object -ComObject Word.Application
$word.Visible = $false
try {
    $doc = $word.Documents.Open($docx.Path, $false, $true)
    $doc.ExportAsFixedFormat($pdf, 17)          # 17 = wdExportFormatPDF
    Write-Output ("Páginas: " + $doc.ComputeStatistics(2))
    $doc.Close($false)
    Write-Output "PDF generado: $pdf"
} finally {
    $word.Quit()
}
