package mx.gmp.cctv;
import org.junit.Test;
import static org.junit.Assert.*;
public class VersionsTest {
    @Test public void comparesNumerically() {
        assertTrue(Versions.newer("v0.10.0","0.9.9"));
        assertFalse(Versions.newer("v0.1.0","0.1.0"));
        assertFalse(Versions.newer("v0.1.0","0.2.0"));
        assertFalse(Versions.newer("v0.2.0-beta","0.1.0"));
        assertFalse(Versions.newer("invalid","0.1.0"));
    }
}
