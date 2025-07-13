package com.asbestosstar.minecraftmappingsobtainer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.io.InputStream;
import org.jboss.dmr.ModelNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import com.asbestosstar.assistremapper.Mappings;

class MappingsObtainerTest {

    @Mock
    private MappingsObtainerUtils mockUtils;
    
    @InjectMocks
    private MappingsObtainer obtainer;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        obtainer = new MappingsObtainer("1.16.5", MinecraftSide.CLIENT);
    }

    @Test
    void testGetVersionJSON_ValidVersion() throws Exception {
        ModelNode mockNode = mock(ModelNode.class);
        when(mockUtils.getFileInputStream(anyString()))
            .thenReturn(getClass().getResourceAsStream("/version_manifest.json"));
        
        ModelNode result = obtainer.getVersionJSON();
        
        assertNotNull(result);
        verify(mockUtils).getFileInputStream(anyString());
    }

    @Test
    void testGetSRG_SuccessfulDownload() throws Exception {
        InputStream mockStream = mock(InputStream.class);
        when(mockUtils.getFileInputStream(anyString())).thenReturn(mockStream);
        
        obtainer.getSRG();
        
        assertTrue(obtainer.input.containsKey("srg"));
        verify(mockUtils).getFileInputStream(contains("joined.tsrg"));
    }

    @Test
    void testGetYarn_VersionNotFound() throws Exception {
        when(mockUtils.getFileInputStream(anyString())).thenReturn(null);
        
        obtainer.getYarn();
        
        assertFalse(obtainer.input.containsKey("yarn"));
        verify(mockUtils).getFileInputStream(contains("versions/yarn"));
    }

    @Test
    void testIsNewerThanVersion_SnapshotComparison() {
        obtainer.version = "21w43a";
        assertTrue(obtainer.isNewerThanVersion("1.18"));
        assertFalse(obtainer.isNewerThanVersion("22w01a"));
    }

    @Test
    void testGetMCP_ValidVersion() throws Exception {
        InputStream mockZip = mock(InputStream.class);
        when(mockUtils.getFileInputStream(anyString())).thenReturn(mockZip);
        
        obtainer.getMCP();
        
        assertTrue(obtainer.input.containsKey("mcp"));
        verify(mockUtils).getFileInputStream(contains("mcp_snapshot"));
    }

    @Test
    void testGenerateCombos_ParchSRGCreation() {
        obtainer.input.put("srg", mock(Mappings.class));
        obtainer.input.put("sugarcane", mock(Mappings.class));
        
        obtainer.generateCombos();
        
        assertTrue(obtainer.input.containsKey("parchsrg"));
    }

    @Test
    void testGetGameInputStream_MergedJar() throws Exception {
        InputStream mockClient = mock(InputStream.class);
        InputStream mockServer = mock(InputStream.class);
        when(mockUtils.getFileInputStream(anyString()))
            .thenReturn(mockClient, mockServer);
        
        InputStream result = obtainer.getGameInputStream();
        
        assertNotNull(result);
        verify(mockUtils, times(2)).getFileInputStream(anyString());
    }

    @Test
    void testIsPre1_OldVersionFormat() {
        obtainer.version = "rd-132211";
        assertTrue(obtainer.isPre1());
    }

    @Test
    void testGetDynamicMappings_KnownVersion() {
        obtainer.version = "16w39c";
        obtainer.getDynamicMappings();
        assertTrue(obtainer.input.containsKey("dynamic-mappings"));
    }
}