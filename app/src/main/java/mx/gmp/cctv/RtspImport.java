package mx.gmp.cctv;

import java.net.URI;

/** Accepts only explicit RTSP URLs. Never imports opaque cloud invitations or tokens. */
final class RtspImport {
    private RtspImport(){}
    static String parse(String value) {
        if(value==null || value.length()>4096) return null;
        String trimmed=value.trim();
        if(trimmed.isEmpty()) return null;
        try {
            URI uri=new URI(trimmed);
            if(!"rtsp".equalsIgnoreCase(uri.getScheme()) || uri.getHost()==null ||
               uri.getFragment()!=null || uri.getPort()>65535 || uri.getPort()==0) return null;
            return trimmed;
        } catch(Exception ignored) {
            return null;
        }
    }
}
