# File Manager Ultimate

Gerenciador de arquivos Android nativo, com foco em personalização e ferramentas avançadas.

## Recursos presentes / em evolução
- Navegação e gerenciamento de arquivos.
- Ícone de pasta personalizável, incluindo recoloração.
- Servidor FTP integrado para transferências.
- Acesso root opcional, condicionado à autorização do usuário.
- Editor de texto e editor hexadecimal.
- Suporte a arquivos compactados (ZIP, RAR e outros formatos compatíveis).
- Visualizadores de imagens e vídeos.
- Editor de código texto com suporte a Assembly 68000 e extensões de projetos Mega Drive: `.ASM`, `.LIB`, `.EQU`, `.S28`, `.BAT`, `.CMD`, `.TST` e outras.
- Arquivos `.OBJ` encaminhados ao visualizador hexadecimal.
- Documentos `.DOC` encaminhados para aplicativos Android compatíveis.
- Analisador estático experimental de executáveis PE/Windows (EXE): identifica arquitetura, formato PE, subsystem, número de seções e possível diretório CLR.

## Limites importantes
O analisador EXE é apenas diagnóstico. Ele não converte programas Windows automaticamente em APK. Para executar um aplicativo Windows no Android é necessário portar/reimplementar o programa ou utilizar uma camada de compatibilidade/virtualização apropriada; compatibilidade não é garantida.

## Desenvolvimento
Build Android via Gradle e GitHub Actions.
