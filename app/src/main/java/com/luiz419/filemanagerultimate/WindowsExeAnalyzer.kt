package com.luiz419.filemanagerultimate

import java.io.File
import java.io.RandomAccessFile

/**
 * Read-only PE/COFF diagnostic for Windows EXE files.
 * It does not execute Windows code and does not claim to generate an APK.
 */
internal fun analyzeWindowsExe(file: File): String {
    if (!file.isFile) return "Arquivo não encontrado."
    if (file.length() < 64L) return "Arquivo muito pequeno para ser um executável PE válido."
    return try {
        RandomAccessFile(file, "r").use { raf ->
            fun u16(offset: Long): Int {
                if (offset < 0 || offset + 2 > raf.length()) throw IllegalArgumentException("offset inválido")
                raf.seek(offset)
                return raf.readUnsignedByte() or (raf.readUnsignedByte() shl 8)
            }
            fun u32(offset: Long): Long {
                if (offset < 0 || offset + 4 > raf.length()) throw IllegalArgumentException("offset inválido")
                raf.seek(offset)
                return raf.readUnsignedByte().toLong() or
                    (raf.readUnsignedByte().toLong() shl 8) or
                    (raf.readUnsignedByte().toLong() shl 16) or
                    (raf.readUnsignedByte().toLong() shl 24)
            }
            raf.seek(0)
            val mz = raf.readUnsignedByte() == 0x4D && raf.readUnsignedByte() == 0x5A
            if (!mz) return@use "Formato: não é MZ/PE\nArquivo: ${file.name}\nNão foi identificado como executável Windows padrão."
            val peOffset = u32(0x3C)
            if (peOffset > raf.length() - 24) return@use "Cabeçalho MZ encontrado, mas o offset PE é inválido ou o arquivo está truncado."
            raf.seek(peOffset)
            val signature = raf.readUnsignedByte() == 0x50 &&
                raf.readUnsignedByte() == 0x45 &&
                raf.readUnsignedByte() == 0 &&
                raf.readUnsignedByte() == 0
            if (!signature) return@use "Cabeçalho MZ encontrado, mas assinatura PE não reconhecida."
            val machine = u16(peOffset + 4)
            val sectionCount = u16(peOffset + 6)
            val optionalSize = u16(peOffset + 20)
            val optionalOffset = peOffset + 24
            val magic = u16(optionalOffset)
            val architecture = when (machine) {
                0x014c -> "x86 (32-bit)"
                0x8664 -> "x64 (AMD64)"
                0xAA64 -> "ARM64"
                0x01c0, 0x01c4 -> "ARM (32-bit)"
                0x0200 -> "IA-64"
                else -> "Desconhecida (machine=0x${machine.toString(16)})"
            }
            val format = when (magic) { 0x10b -> "PE32"; 0x20b -> "PE32+"; else -> "PE opcional desconhecido" }
            val characteristics = u16(peOffset + 22)
            val isDll = characteristics and 0x2000 != 0
            val directoryBase = if (magic == 0x20b) optionalOffset + 112 else optionalOffset + 96
            val clrDirectoryOffset = directoryBase + 14 * 8
            val hasClr = optionalSize >= (clrDirectoryOffset - optionalOffset + 8) &&
                u32(clrDirectoryOffset) != 0L && u32(clrDirectoryOffset + 4) != 0L
            val subsystemOffset = if (magic == 0x20b) optionalOffset + 68 else optionalOffset + 68
            val subsystem = if (optionalSize >= 70) u16(subsystemOffset) else -1
            val subsystemName = when (subsystem) {
                2 -> "GUI Windows"
                3 -> "Console Windows"
                1 -> "Native"
                9 -> "Windows CE GUI"
                else -> "Outro/indeterminado ($subsystem)"
            }
            "Análise estática concluída\n" +
                "Arquivo: ${file.name}\nTamanho: ${file.length()} bytes\nArquitetura: $architecture\nFormato: $format\n" +
                "Tipo: ${if (isDll) "DLL" else "Executável"}\nSubsystem: $subsystemName\nSeções: $sectionCount\n" +
                "Runtime .NET/CLR: ${if (hasClr) "possivelmente presente" else "não detectado no diretório CLR"}\n\n" +
                "Compatibilidade APK: não convertível diretamente por este diagnóstico. É preciso portar o código para Android ou usar ambiente compatível; dependências, APIs Win32 e arquitetura precisam ser avaliadas."
        }
    } catch (e: Exception) {
        "Não foi possível analisar o EXE: ${e.message ?: "arquivo inválido"}"
    }
}
