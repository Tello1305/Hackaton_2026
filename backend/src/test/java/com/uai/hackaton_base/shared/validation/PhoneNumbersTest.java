package com.uai.hackaton_base.shared.validation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PhoneNumbersTest {

    @Test
    void guardaElNumeroSinEspaciosNiSignos() {
        assertEquals("+51987654321", PhoneNumbers.normalize("+51 987 654 321"));
        assertEquals("+51987654321", PhoneNumbers.normalize(" +51 (987) 654-321 "));
        assertEquals("+51987654321", PhoneNumbers.normalize("0051987654321"));
    }

    @Test
    void elNumeroEsOpcional() {
        assertNull(PhoneNumbers.normalize(null));
        assertNull(PhoneNumbers.normalize("   "));
        assertTrue(PhoneNumbers.isValid(null));
        assertTrue(PhoneNumbers.isValid(""));
    }

    @Test
    void exigeElCodigoDePais() {
        assertFalse(PhoneNumbers.isValid("987654321"));
        assertFalse(PhoneNumbers.isValid("+51 abc"));
        assertFalse(PhoneNumbers.isValid("+0 987 654 321"));
        assertFalse(PhoneNumbers.isValid("+51 98"));
        assertThrows(IllegalArgumentException.class, () -> PhoneNumbers.normalize("987654321"));
    }

    @Test
    void entiendeElRemitenteTalComoLoEntregaWhatsApp() {
        assertEquals("+51987654321", PhoneNumbers.fromWhatsApp("51987654321"));
        assertEquals("+51987654321", PhoneNumbers.fromWhatsApp("+51987654321"));
        assertEquals("+51987654321", PhoneNumbers.fromWhatsApp("whatsapp:+51987654321"));
        assertEquals("+51987654321", PhoneNumbers.fromWhatsApp("51987654321@c.us"));
        assertEquals("+51987654321", PhoneNumbers.fromWhatsApp("51987654321@s.whatsapp.net"));
        assertNull(PhoneNumbers.fromWhatsApp("no es un número"));
        assertNull(PhoneNumbers.fromWhatsApp(null));
    }
}
