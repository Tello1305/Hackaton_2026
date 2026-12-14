package com.uai.hackaton_base.shared.validation;

import org.springframework.util.StringUtils;

import java.util.regex.Pattern;

/**
 * Números de teléfono en formato internacional: "+" seguido del código de país y el número, sin espacios.
 * Ejemplo: "+51987654321". Es el mismo formato que usa WhatsApp, y así un número se compara siempre igual.
 */
public final class PhoneNumbers {

    public static final String FORMAT_MESSAGE = "Escribe el número con el código de país, por ejemplo +51 987 654 321";

    private static final Pattern INTERNATIONAL = Pattern.compile("^\\+[1-9]\\d{7,14}$");

    private PhoneNumbers() {
    }

    /** true si el texto está vacío (el número es opcional) o es un número con código de país. */
    public static boolean isValid(String raw) {
        return !StringUtils.hasText(raw) || INTERNATIONAL.matcher(clean(raw)).matches();
    }

    /**
     * Deja el número listo para guardar: "+51 987 654 321" pasa a "+51987654321".
     * Un texto vacío devuelve null (sin número).
     */
    public static String normalize(String raw) {
        if (!StringUtils.hasText(raw)) {
            return null;
        }
        String phone = clean(raw);
        if (!INTERNATIONAL.matcher(phone).matches()) {
            throw new IllegalArgumentException(FORMAT_MESSAGE);
        }
        return phone;
    }

    /**
     * Convierte el remitente de un mensaje de WhatsApp al formato guardado.
     * Acepta las formas en que lo entregan las distintas integraciones:
     * "51987654321", "+51987654321", "whatsapp:+51987654321" y "51987654321@c.us".
     * Devuelve null si el texto no es un número.
     */
    public static String fromWhatsApp(String sender) {
        if (!StringUtils.hasText(sender)) {
            return null;
        }
        String digits = sender.trim().replaceFirst("(?i)^whatsapp:", "").replaceFirst("@.*$", "").replaceAll("\\D", "");
        String phone = "+" + digits;
        return INTERNATIONAL.matcher(phone).matches() ? phone : null;
    }

    private static String clean(String raw) {
        return raw.replaceAll("[\\s().-]", "").replaceFirst("^00", "+");
    }
}
