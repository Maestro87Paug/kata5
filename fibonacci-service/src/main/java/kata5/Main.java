package kata5;

import java.net.InetAddress;

public class Main {
    public static void main(String[] args) throws Exception {
        if (args.length != 4 && args.length != 5) {
            throw new IllegalArgumentException("Uso: id host puerto urlConsul [nombreServicio]");
        }
        String service = args.length == 5 ? args[4] : "fibonacci-v1";
        String address = "0.0.0.0".equals(args[1])
                ? InetAddress.getLocalHost().getHostAddress() : args[1];
        Webservice webservice = new Webservice(args[0], args[1], Integer.parseInt(args[2]),
                new ConsulRegistry(args[3], service, address));
        webservice.start();
    }
}
