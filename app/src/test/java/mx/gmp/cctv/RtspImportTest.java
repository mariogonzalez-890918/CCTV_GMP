package mx.gmp.cctv;

import org.junit.Test;
import static org.junit.Assert.*;

public class RtspImportTest {
    @Test public void acceptsExplicitStreamsOnly(){
        assertEquals("rtsp://192.168.1.8:554/live",RtspImport.parse(" rtsp://192.168.1.8:554/live "));
        assertEquals("rtsp://user:pass@camera.local/live",RtspImport.parse("rtsp://user:pass@camera.local/live"));
        assertNull(RtspImport.parse("https://example.com/share?token=opaque"));
        assertNull(RtspImport.parse("cloudlink://device/12345"));
        assertNull(RtspImport.parse("rtsp://"));
        assertNull(RtspImport.parse("rtsp://camera.local:65536/live"));
        assertNull(RtspImport.parse("rtsp://camera.local/live#fragment"));
        assertNull(RtspImport.parse("rtsp://camera.local/live\nhttps://example.com"));
        assertNull(RtspImport.parse(null));
    }
}
