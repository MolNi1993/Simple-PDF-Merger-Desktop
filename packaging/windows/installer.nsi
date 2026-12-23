; Installer for Windows. Installs for the current user, without administrator rights.
; Called by packaging/build-packages.sh with /DVERSION, /DFILES (program folder), /DICON, /DWIZARD and /DOUTPUT.
Unicode true
!include "MUI2.nsh"
!include "FileFunc.nsh"

!define NAME "Simple PDF Merger"
!define KEY "Software\Microsoft\Windows\CurrentVersion\Uninstall\SimplePDFMerger"

Name "${NAME}"
OutFile "${OUTPUT}"
InstallDir "$LOCALAPPDATA\Programs\${NAME}"
InstallDirRegKey HKCU "${KEY}" "InstallLocation"
RequestExecutionLevel user
SetCompressor /SOLID lzma
SetCompressorDictSize 64
ManifestDPIAware true
BrandingText "${NAME} ${VERSION}"

VIProductVersion "${VERSION}.0.0"
VIAddVersionKey "ProductName" "${NAME}"
VIAddVersionKey "ProductVersion" "${VERSION}"
VIAddVersionKey "FileVersion" "${VERSION}"
VIAddVersionKey "FileDescription" "${NAME} Setup"
VIAddVersionKey "CompanyName" "The Simple PDF Merger authors"
VIAddVersionKey "LegalCopyright" "Apache License 2.0"

!define MUI_ICON "${ICON}"
!define MUI_UNICON "${ICON}"
!define MUI_WELCOMEFINISHPAGE_BITMAP "${WIZARD}"
!define MUI_WELCOMEFINISHPAGE_BITMAP_STRETCH AspectFitHeight
!define MUI_ABORTWARNING
!define MUI_COMPONENTSPAGE_NODESC
!insertmacro MUI_PAGE_DIRECTORY
!insertmacro MUI_PAGE_COMPONENTS
!insertmacro MUI_PAGE_INSTFILES
!define MUI_FINISHPAGE_RUN "$INSTDIR\${NAME}.exe"
!insertmacro MUI_PAGE_FINISH
!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES

; The setup follows the language of Windows; English is used for all others.
!insertmacro MUI_LANGUAGE "English"
!insertmacro MUI_LANGUAGE "German"
!insertmacro MUI_LANGUAGE "French"
!insertmacro MUI_LANGUAGE "Spanish"
!insertmacro MUI_LANGUAGE "PortugueseBR"
!insertmacro MUI_LANGUAGE "Portuguese"
!insertmacro MUI_LANGUAGE "Russian"
!insertmacro MUI_LANGUAGE "SimpChinese"
!insertmacro MUI_LANGUAGE "Hindi"
!insertmacro MUI_LANGUAGE "Arabic"

!macro TEXTS LANGUAGE DESKTOP RUNNING
  LangString DESKTOP ${LANG_${LANGUAGE}} "${DESKTOP}"
  LangString RUNNING ${LANG_${LANGUAGE}} "${RUNNING}"
!macroend
!insertmacro TEXTS ENGLISH "Desktop shortcut" "${NAME} is still running. Please close it, then choose Retry."
!insertmacro TEXTS GERMAN "Verknüpfung auf dem Desktop" "${NAME} läuft noch. Bitte die App schließen und dann „Wiederholen“ wählen."
!insertmacro TEXTS FRENCH "Raccourci sur le bureau" "${NAME} est encore ouvert. Veuillez le fermer, puis choisir « Réessayer »."
!insertmacro TEXTS SPANISH "Acceso directo en el escritorio" "${NAME} sigue abierto. Ciérralo y elige «Reintentar»."
!insertmacro TEXTS PORTUGUESEBR "Atalho na área de trabalho" "O ${NAME} ainda está aberto. Feche-o e escolha “Repetir”."
!insertmacro TEXTS PORTUGUESE "Atalho no ambiente de trabalho" "O ${NAME} ainda está aberto. Feche-o e escolha “Repetir”."
!insertmacro TEXTS RUSSIAN "Ярлык на рабочем столе" "${NAME} ещё работает. Закройте приложение и нажмите «Повторить»."
!insertmacro TEXTS SIMPCHINESE "桌面快捷方式" "${NAME} 仍在运行。请先关闭它，然后选择“重试”。"
!insertmacro TEXTS HINDI "डेस्कटॉप शॉर्टकट" "${NAME} अभी चल रहा है। कृपया उसे बंद करें, फिर “पुनः प्रयास” चुनें।"
!insertmacro TEXTS ARABIC "اختصار على سطح المكتب" "لا يزال ${NAME} قيد التشغيل. يُرجى إغلاقه ثم اختيار «إعادة المحاولة»."

; A running program cannot be opened for writing.
!macro CLOSED
  ${Do}
    ClearErrors
    ${IfNot} ${FileExists} "$INSTDIR\${NAME}.exe"
      ${ExitDo}
    ${EndIf}
    FileOpen $0 "$INSTDIR\${NAME}.exe" a
    ${IfNot} ${Errors}
      FileClose $0
      ${ExitDo}
    ${EndIf}
    MessageBox MB_RETRYCANCEL|MB_ICONEXCLAMATION "$(RUNNING)" /SD IDCANCEL IDRETRY +2
    Abort
  ${Loop}
!macroend

Section "${NAME}"
  SectionIn RO
  !insertmacro CLOSED
  ; Only an earlier installation is cleaned up, never another folder that happens to have the same subfolders.
  ${If} ${FileExists} "$INSTDIR\Uninstall.exe"
    RMDir /r "$INSTDIR\runtime"
    RMDir /r "$INSTDIR\app"
    RMDir /r "$INSTDIR\licenses"
  ${EndIf}
  SetOutPath "$INSTDIR"
  File /r "${FILES}\*.*"
  WriteUninstaller "$INSTDIR\Uninstall.exe"
  CreateShortcut "$SMPROGRAMS\${NAME}.lnk" "$INSTDIR\${NAME}.exe"
  WriteRegStr HKCU "${KEY}" "DisplayName" "${NAME}"
  WriteRegStr HKCU "${KEY}" "DisplayVersion" "${VERSION}"
  WriteRegStr HKCU "${KEY}" "DisplayIcon" "$INSTDIR\${NAME}.exe"
  WriteRegStr HKCU "${KEY}" "Publisher" "The Simple PDF Merger authors"
  WriteRegStr HKCU "${KEY}" "InstallLocation" "$INSTDIR"
  WriteRegStr HKCU "${KEY}" "UninstallString" '"$INSTDIR\Uninstall.exe"'
  WriteRegStr HKCU "${KEY}" "QuietUninstallString" '"$INSTDIR\Uninstall.exe" /S'
  WriteRegDWORD HKCU "${KEY}" "NoModify" 1
  WriteRegDWORD HKCU "${KEY}" "NoRepair" 1
  ${GetSize} "$INSTDIR" "/S=0K" $0 $1 $2
  IntFmt $0 "0x%08X" $0
  WriteRegDWORD HKCU "${KEY}" "EstimatedSize" "$0"
SectionEnd

Section "$(DESKTOP)" SEC_DESKTOP
  SetOutPath "$INSTDIR"
  CreateShortcut "$DESKTOP\${NAME}.lnk" "$INSTDIR\${NAME}.exe"
SectionEnd

Section "Uninstall"
  !insertmacro CLOSED
  RMDir /r "$INSTDIR\runtime"
  RMDir /r "$INSTDIR\app"
  RMDir /r "$INSTDIR\licenses"
  Delete "$INSTDIR\LICENSE.txt"
  Delete "$INSTDIR\NOTICE.txt"
  Delete "$INSTDIR\${NAME}.exe"
  Delete "$INSTDIR\Uninstall.exe"
  RMDir "$INSTDIR"
  Delete "$SMPROGRAMS\${NAME}.lnk"
  Delete "$DESKTOP\${NAME}.lnk"
  DeleteRegKey HKCU "${KEY}"
  ; Settings and logs in %APPDATA%\Simple-PDF-Merger stay; working files do not.
  RMDir /r "$LOCALAPPDATA\Simple-PDF-Merger"
SectionEnd
