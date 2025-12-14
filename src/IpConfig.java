import java.io.*;
import java.util.*;

public class IpConfig {
	private String serverIP = "localhost";
	private int serverPort = 59001;
	
	/**
	 * config.dat파일로부터 서버의 주소, 포트를 가져옵니다
	 * 
	 * 만약 config.dat파일이 없을 경우에는 기본적으로 저장되어있는 주소와 포트를 가져와 파일을 만듭니다.
	 * 
	 */
	public IpConfig() {
		String fileName = "config.dat";
		File file = new File(fileName);
		PrintWriter pr = null;
		Scanner sc = null;
		
		if(!file.exists()) {
			try {
				pr = new PrintWriter(new FileWriter(fileName));
				pr.println(serverIP);
				pr.println(serverPort);
				System.out.println("Success to create default IpConfig file");
			} 
			catch (IOException e) {
				System.out.println(e.getMessage());
			}
			finally {
				if(pr != null) {
					pr.close();
				}
			}
		}
		
		try {
			sc = new Scanner(file);
			serverIP = sc.nextLine();
			serverPort = Integer.parseInt(sc.nextLine());
		}
		catch (IOException e) {
			System.out.println(e.getMessage());
		}
		finally {
			if(sc != null) {
				sc.close();
			}
		}
	}
	
	public String getServerIP() {
		return this.serverIP;
	}
	
	public int getServerPort() {
		return this.serverPort;
	}
	
}
