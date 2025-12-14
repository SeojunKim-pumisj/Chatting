import java.io.IOException;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Scanner;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;


/**
 * The client follows the following Chat Protocol. When the server sends "ACCESSCHECK" the
 * client replies with "LOGIN" or "SIGNUP".
 * 클라이언트는 다음과 같은 프로토콜을 따릅니다.
 * 
 * 서버가 "ACCESSCHECK"를 보내면 클라이언트는 "LOGIN" 또는 "SIGNUP" 요청을 보냅니다.
 * 
 * 회원가입시, 사용자 이름이 중복이라면 "SIGNUPFAIL" 프로토콜을 수신하고,
 * 정상적으로 처리되면 "SIGNUPSUCCESS" 프로토콜을 수신합니다.
 * 
 * 로그인할 때 해당 username으로 채팅방에 접속중이라면 "ALREADYJOINED" 프로토콜을 수신합니다.
 * 
 * 서버가 "MESSAGE" 프로토콜을 보내면, 그 뒤에 오는 모든 문자열은 클라이언트 메시지 영역에 표시됩니다.
 */
public class ChatClient {

	private LoginDialog dialog;
	
    String serverAddress;
    int port;
    Scanner in;
    PrintWriter out;

    JFrame frame = new JFrame("Chatter");
    JTextField textField = new JTextField(50);
    JTextArea messageArea = new JTextArea(16, 50);

    /**
     * 현재 온라인인 유저들의 목록을 담습니다.
     */
    DefaultListModel<String> userListModel = new DefaultListModel<>();
    JList<String> userList = new JList<>(userListModel);

    public ChatClient(String serverAddress, int port) {
        this.serverAddress = serverAddress;
        this.port = port;

        textField.setEditable(false);
        messageArea.setEditable(false);

        // 채팅메시지의 스크롤
        JScrollPane messageScroll = new JScrollPane(messageArea);

        // 오른쪽 사이드바의 제목과 목록
        JPanel userPanel = new JPanel(new BorderLayout());
        JLabel listLabel = new JLabel("Wisper List", SwingConstants.CENTER);
        userPanel.add(listLabel, BorderLayout.NORTH);
        userPanel.add(new JScrollPane(userList), BorderLayout.CENTER);
        userPanel.setPreferredSize(new java.awt.Dimension(150, 0));

        userList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        
        frame.getContentPane().add(textField, BorderLayout.SOUTH);
        frame.getContentPane().add(messageScroll, BorderLayout.CENTER);
        frame.getContentPane().add(userPanel, BorderLayout.EAST);

        frame.pack();

        textField.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
            	String message = textField.getText();
            	
            	// 귓속말 명령어
            	if(message.startsWith("/w")) {
            		String[] line = message.split(" ", 3);
            		String user = line[1];
            		String body = line[2];
            		out.println("WHISPER " + user + " " + body);
            	}
            	// 종료 명령어
            	else if(message.startsWith("/quit")) {
            		out.println("QUIT");
            	}
            	else {
            		out.println("MESSAGE " + textField.getText());
            	}
                textField.setText("");
            }
        });
        
        userList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                String selectedUser = userList.getSelectedValue();

                textField.setText("/w " + selectedUser + " ");
                textField.requestFocus();
            }
        });
    }
    
    // 로그인 또는 회원가입이 실패했을 경우, 사용자에게 재입력을 요청하고 서버에 다시 전송합니다.
    private void showDialogAndSend() {
    	dialog.reset();
        dialog.setVisible(true);
        
        String username = dialog.getUsername();
        String password = dialog.getPassword();
        String action = dialog.getAction();
        
        if (action != null) { 
            out.println(action + " " + username + " " + password);
        }
        else {
        	System.exit(0);
        }
    }
    
    private void run() throws IOException {
        try {
            Socket socket = new Socket(serverAddress, port);
            in = new Scanner(socket.getInputStream());
            out = new PrintWriter(socket.getOutputStream(), true);

            while (in.hasNextLine()) {
                String line = in.nextLine();
                System.out.println(line);
                
                if (line.startsWith("ACCESSCHECK")) {
                	// 로그인이 성공할때까지 GUI를 띄웁니다
                	if (dialog == null) {
                        dialog = new LoginDialog(frame);
                    }
                	showDialogAndSend();
                }
                else if (line.startsWith("LOGINSUCCESS")) {
                    this.frame.setTitle("Chatter - " + line.substring(13));
                    textField.setEditable(true);
                    dialog.setVisible(false);
                }
                else if (line.startsWith("LOGINFAIL")) {   
                	JOptionPane.showMessageDialog(frame,
                            "Login failed: invalid username or password",
                            "Login Error",
                            JOptionPane.ERROR_MESSAGE);
                	showDialogAndSend();
                }
                else if (line.startsWith("SIGNUPSUCCESS")) {
                	JOptionPane.showMessageDialog(frame,
                            "Signup success: let's login",
                            "Signup Successs",
                            JOptionPane.INFORMATION_MESSAGE);
                	showDialogAndSend();
                }
                else if (line.startsWith("SIGNUPFAIL")) {   
                	JOptionPane.showMessageDialog(frame,
                            "Signup failed: username already exists",
                            "Signup Error",
                            JOptionPane.ERROR_MESSAGE);
                	showDialogAndSend();
                }
                else if (line.startsWith("ALREADYJOINED")) {
                	JOptionPane.showMessageDialog(frame,
                            "Signup failed: you're already in chatting room",
                            "Signup Error",
                            JOptionPane.ERROR_MESSAGE);
                	showDialogAndSend();
                }
                else if (line.startsWith("MESSAGE")) {
                    messageArea.append(line.substring(8) + "\n");
                }
                else if (line.startsWith("USERLIST")) {
                	System.out.println(line);
                	String users = line.substring(9).trim();
                    updateUserList(users);
                }
            }
        }
        finally {
            frame.setVisible(false);
            frame.dispose();
        }
    }

    /**
     * 현재 온라인인 유저의 리스트를 업데이트합니다.
     */
    private void updateUserList(String users) {
        userListModel.clear();

        if (!users.isEmpty()) {
            String[] names = users.split(",");
            for (String name : names) {
                userListModel.addElement(name.trim());
            }
        }
    }

    public static void main(String[] args) throws Exception {
        IpConfig conf = new IpConfig();
    	
    	ChatClient client = new ChatClient(conf.getServerIP(), conf.getServerPort());
        client.frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        client.frame.setVisible(true);
        client.run();
    }
}

/**
 * 로그인 창의 GUI는 로그인 버튼과 회원가입 버튼으로 구성되어, 유저가 보내는 프로토콜이 "LOGIN"인지 "SIGNUP"인지 결정합니다.
 */
class LoginDialog extends JDialog {

    private JTextField usernameField;
    private JPasswordField passwordField;
    private JButton loginButton;
    private JButton signupButton;

    private String username;
    private String password;
    private String action;

    public LoginDialog(JFrame parent) {
        super(parent, "Login / Sign Up", true);
        setLayout(new BorderLayout());

        JPanel formPanel = new JPanel(new GridLayout(2, 2, 5, 5));
        formPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        formPanel.add(new JLabel("Username:"));
        usernameField = new JTextField(15);
        formPanel.add(usernameField);

        formPanel.add(new JLabel("Password:"));
        passwordField = new JPasswordField(15);
        formPanel.add(passwordField);

        add(formPanel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel();
        loginButton = new JButton("Login");
        signupButton = new JButton("Sign Up");

        buttonPanel.add(loginButton);
        buttonPanel.add(signupButton);
        add(buttonPanel, BorderLayout.SOUTH);

        loginButton.addActionListener(e -> {
            username = usernameField.getText().trim();
            password = new String(passwordField.getPassword()).trim();
            action = "LOGIN";
            setVisible(false);
        });

        signupButton.addActionListener(e -> {
            username = usernameField.getText().trim();
            password = new String(passwordField.getPassword()).trim();
            action = "SIGNUP";
            setVisible(false);
        });
    
        pack();
    }
    
    public void reset() {
        action = null;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public String getAction() {
        return action;
    }
}
