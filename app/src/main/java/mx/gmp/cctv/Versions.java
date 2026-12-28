package mx.gmp.cctv;

final class Versions {
    private Versions() {}
    static boolean newer(String published, String installed) {
        if (published==null || installed==null) return false;
        String a=published.replaceFirst("^v",""), b=installed.replaceFirst("^v","");
        if (!a.matches("[0-9]+\\.[0-9]+\\.[0-9]+") || !b.matches("[0-9]+\\.[0-9]+\\.[0-9]+")) return false;
        String[] av=a.split("\\."), bv=b.split("\\.");
        try {
            for(int i=0;i<3;i++) {
                int cmp=Integer.compare(Integer.parseInt(av[i]),Integer.parseInt(bv[i]));
                if(cmp!=0) return cmp>0;
            }
        } catch(NumberFormatException ignored) { return false; }
        return false;
    }
}
