package com.uai.hackaton_base.modules.requirements.application;

/** Un archivo de evidencia listo para enviarse al navegador. */
public record EvidenceFile(String fileName, String contentType, byte[] data) {
}
