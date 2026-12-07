Unicode true
Name "Rayo Browser"
OutFile "RayoBrowser-Setup.exe"
InstallDir "$LOCALAPPDATA\Programs\RayoBrowser"
RequestExecutionLevel user
SetCompressor /SOLID lzma
Page directory
Page instfiles
UninstPage uninstConfirm
UninstPage instfiles
Section "Rayo Browser"
  SetOutPath "$INSTDIR"
  File /r "publish\*"
  CreateDirectory "$SMPROGRAMS\Rayo Browser"
  CreateShortcut "$SMPROGRAMS\Rayo Browser\Rayo Browser.lnk" "$INSTDIR\RayoBrowser.exe"
  CreateShortcut "$DESKTOP\Rayo Browser.lnk" "$INSTDIR\RayoBrowser.exe"
  WriteUninstaller "$INSTDIR\Uninstall.exe"
  WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\RayoBrowser" "DisplayName" "Rayo Browser"
  WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\RayoBrowser" "UninstallString" '"$INSTDIR\Uninstall.exe"'
SectionEnd
Section "Uninstall"
  Delete "$DESKTOP\Rayo Browser.lnk"
  Delete "$SMPROGRAMS\Rayo Browser\Rayo Browser.lnk"
  RMDir "$SMPROGRAMS\Rayo Browser"
  DeleteRegKey HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\RayoBrowser"
  RMDir /r "$INSTDIR"
SectionEnd