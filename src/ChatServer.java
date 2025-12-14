import java.io.IOException;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Scanner;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 클라이언트는 "LOGIN" 또는 "SIGNUP" 프로토콜을 사용하여 서버에 로그인을 요청하며, 
 * 서버는 해당 사용자 이름이 파일 목록에 존재하는지 검증합니다.
 *
 * 회원가입할 때 회원 목록에 username이 없는 경우 회원 파일이 생성되며, salt값과 해시된 비밀번호가 저장됩니다.
 * 
 * 로그인이 성공하면 사용자는 채팅방에 들어갈 수 있으며, 우측 사이드바의 이름을 클릭하여 귓속말을 보낼 수 있습니다.
 * 
 * 채팅에 참여하는 사용자들의 세션 정보는 "ConcurrentHashMap"에 저장되어 관리됩니다.
 */
public class ChatServer {

	// 귓속말 기능을 위한 hash map 구조
    private static ConcurrentHashMap<String, PrintWriter> writers = new ConcurrentHashMap<>();

    public static void main(String[] args) throws Exception {
        System.out.println("The chat server is running...");
        ExecutorService pool = Executors.newFixedThreadPool(500);

        try (ServerSocket listener = new ServerSocket(59001)) {
            while (true) {
                pool.execute(new Handler(listener.accept()));
            }
        }
    }

    private static class Handler implements Runnable {
        private String name;
        private Socket socket;
        private Scanner in;
        private PrintWriter out;

        /**
         * 핸들러 스레드를 구성하고 소켓을 안전하게 보관합니다.
		 * 모든 중요한 작업은 run 메서드에서 수행됩니다.
         */
        public Handler(Socket socket) {
            this.socket = socket;
        }

        /**
         * 현재 채팅방의 유저 목록을 반환합니다.
         */
        public String BroadcastUserList() {
            StringBuilder sb = new StringBuilder();

            int i = 0;
            int size = writers.size();

            for (String key : writers.keySet()) {
                sb.append(key);
                if (i < size - 1) sb.append(",");
                i++;
            }

            return sb.toString();
        }
        
        /**
         * 이 스레드의 클라이언트 서비스를 제공합니다. 
         * 성공적으로 로그인이 될 때까지 유저에게 로그인 요청을 하며 
         * 로그인에 성공할 경우 해당 클라이언트의 출력 스트림을 전역 집합에 등록합니다.
         * 이후에는 반복적으로 입력을 받아 모든 클라이언트에게 브로드캐스트합니다.
         */
        public void run() {
            try {
                in = new Scanner(socket.getInputStream());
                out = new PrintWriter(socket.getOutputStream(), true);
                
                out.println("ACCESSCHECK");
                
                // 올바른 username과 비밀번호를 입력하고 중복되지 않은 ID를 받을 때까지 반복적으로 로그인을 요청합니다.
                while (true) {
                    String line = in.nextLine();
                    
                    System.out.println(line);
                    String[] body = line.split(" ");
                    String attemptName = body[1];
                    String pwd = body[2];
                    
                    UserManage um = new UserManage();
                    if(body[0].startsWith("LOGIN")) {
                    	if(writers.containsKey(attemptName)) {
                    		out.println("ALREADYJOINED");
                    	}
                    	else if(um.login(attemptName, pwd)) {
                    		this.name = attemptName;
                    		writers.put(name, out);
                    		break;
                    	}
                    	else out.println("LOGINFAIL");
                    	
                    }
                    else if(body[0].startsWith("SIGNUP")) {
                    	if(um.SignUp(attemptName, pwd)) out.println("SIGNUPSUCCESS");
                    	else out.println("SIGNUPFAIL");
                    }
                }

                // 로그인에 성공하면 채팅방에 있는 모든 유저에게 알립니다.
                out.println("LOGINSUCCESS " + name);
                for (PrintWriter writer : writers.values()) {
                    writer.println("MESSAGE " + name + " has joined");
                    writer.println("USERLIST " + BroadcastUserList());
                }

                // 이 클라이언트로부터 메시지를 받아 채팅방에 뿌립니다.
                while (true) {
                    String input = in.nextLine();
                    System.out.println(input);
                    
                    // 서버로부터 클라이언트의 접속을 끊습니다.
                    if (input.startsWith("QUIT")) {
                        return;
                    }
                    else if(input.startsWith("MESSAGE")){
                    	// 모든 유저에게 메시지를 전달합니다.
                        for (PrintWriter writer : writers.values()) {
                            writer.println("MESSAGE " + name + ": " + input.substring(8));
                        }
                    }
                    // 특정 유저에게 귓속말합니다.
                    else if(input.startsWith("WHISPER")) {
                    	String[] line = input.split(" ", 3);
                    	
                    	if (line.length < 3) continue;
                		String user = line[1];
                		String body = line[2];
                		
                    	PrintWriter writer = writers.get(user);
                    	
                    	if(writer != null) {
                    		writer.println("MESSAGE (whisper)" + name + ": " + body);
                        	out.println("MESSAGE (whisper)" + name + ": " + body);
                    	}
                    }
                }
            } catch (Exception e) {
                System.out.println(e);
            } finally {
                if (name != null) {
                    System.out.println(name + " is leaving");
                    writers.remove(name);

                    // 클라이언트 리스트를 업데이트합니다.
                    for (PrintWriter writer : writers.values()) {
                        writer.println("MESSAGE " + name + " has left");
                        writer.println("USERLIST " + BroadcastUserList());
                    }
                }

                try { socket.close(); } catch (IOException e) {}
            }
        }
    }
}
