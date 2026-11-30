package kata5;

public class Main {

	static void main(String[] args) throws Exception {
		Webservice.create()
				.id(args[0])
				.ip(args[1])
				.port(Integer.parseInt(args[2]))
				.consul(args[3])
				.start();
	}
}
