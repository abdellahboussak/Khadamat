/*
 * Projet : KHADAMAT
 * Fichier : ErrorMapperTest.java
 * Description : Tests unitaires de la conversion des codes d'erreur de l'API en messages francais
 * Responsable(s) :
 * - BOUSSAK Abderrahman
 */
package com.example.khadamat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import com.example.khadamat.core.ErrorMapper;

import org.junit.Test;

public class ErrorMapperTest {

    @Test
    public void nullAndUnknownCodesGiveGenericMessage() {
        assertEquals(R.string.err_generic, ErrorMapper.messageRes(null));
        assertEquals(R.string.err_generic, ErrorMapper.messageRes("SOMETHING_NEW"));
    }

    @Test
    public void knownCodesGiveSpecificMessages() {
        assertEquals(R.string.err_network, ErrorMapper.messageRes("NETWORK_ERROR"));
        assertEquals(R.string.err_invalid_credentials, ErrorMapper.messageRes("INVALID_CREDENTIALS"));
        assertEquals(R.string.err_chat_closed, ErrorMapper.messageRes("CHAT_CLOSED"));
        assertNotEquals(R.string.err_generic, ErrorMapper.messageRes("SLOT_UNAVAILABLE"));
    }

    @Test
    public void verificationPhotoCodesGiveSpecificMessages() {
        assertEquals(R.string.err_invalid_card_name, ErrorMapper.messageRes("INVALID_CARD_NAME"));
        assertEquals(R.string.err_invalid_image, ErrorMapper.messageRes("INVALID_IMAGE"));
    }
}
