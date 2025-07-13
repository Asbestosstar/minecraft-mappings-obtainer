package com.asbestosstar.minecraftmappingsobtainer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.asbestosstar.assistremapper.Mappings;
import com.asbestosstar.assistremapper.mappings.PDMEMappings;

public class MappingConverterTest {

    private MappingConverter converter;
    private PDMEMappings clientMappings;
    private PDMEMappings serverMappings;

    @BeforeEach
    void setUp() {
        converter = new MappingConverter("1.16.5");

        // Client mappings: client.A → intermediary.A
        clientMappings = new PDMEMappings();
        clientMappings.classes.put("client.A", "intermediary.A");
        converter.client.input.put("fabric-intermediary", clientMappings); // Correct key "client"

        // Server mappings: server.A → intermediary.A
        serverMappings = new PDMEMappings();
        serverMappings.classes.put("server.A", "intermediary.A");
        converter.server.input.put("fabric-intermediary", serverMappings); // Correct key "server"
    }

    @Test
    void testConvertClientToServer_Success() {
        Mappings result = converter.convertClientToServer();
        assertNotNull(result);
        assertEquals("server.A", result.getClasses().get("client.A"));
    }

    @Test
    void testConvertServerToClient_Success() {
        Mappings result = converter.convertServerToClient();
        assertNotNull(result);
        assertEquals("client.A", result.getClasses().get("server.A"));
    }

//    @Test
//    void testConvertClientToServer_MissingClient() {
//        converter.client.input.remove("client");
//        assertNull(converter.convertClientToServer());
//    }
//
//    @Test
//    void testConvertServerToClient_MissingServer() {
//        converter.server.input.remove("server");
//        assertNull(converter.convertServerToClient());
//    }
}