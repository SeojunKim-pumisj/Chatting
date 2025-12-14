import java.io.*;
import java.util.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;

public class UserManage {
	
	// 각 유저별로 salt를 생성합니다
	public String GetSalt() {
        SecureRandom sr = new SecureRandom();
        byte[] salt = new byte[20];

        sr.nextBytes(salt);

        StringBuffer sb = new StringBuffer();
        for(byte b : salt) {
            sb.append(String.format("%02x", b));
        }

        return sb.toString();
    }
	
	// 입력받은 비밀번호와 생성된 salt값로 SHA-256을 이용해 해싱합니다.
	public String GetHashedPwd(String pwd, String salt) {
        String result = "";
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");

            md.update((pwd + salt).getBytes());
            byte[] pwdSalt = md.digest();

            StringBuffer sb = new StringBuffer();
            for(byte b : pwdSalt) {
                sb.append(String.format("%02x", b));
            }

            result = sb.toString();

        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }

        return result;
    }
	
	/**
	 * 만약 서버로부터 수신한 사용자 ID와 일치하는 파일이 없다면 salt, 해시된 비밀번호, 최종 로그인 일시가 저장됩니다.
	 * 해당 파일이 이미 존재할 경우, 회원가입할 수 없습니다.
	 */
	public synchronized boolean SignUp(String user, String pwd) throws Exception {
        File userFile = new File(user + ".dat");

        // 
        if (userFile.exists()) {
            return false;
        }

        String salt = GetSalt();

        String hash = GetHashedPwd(pwd, salt);

        Properties props = new Properties();
        props.setProperty("user", user);
        props.setProperty("salt", salt);
        props.setProperty("passwordHash", hash);
        props.setProperty("lastLogin", LocalDateTime.now().toString());

        try (PrintWriter pw = new PrintWriter(userFile)) {
            props.store(pw, "User data");
        }

        return true;
    }
	
	/**
	 * 서버로부터 수신한 ID와 일치하는 파일이 없거나 동일한 salt값으로 해시한 비밀번호 값이
	 * 이전에 저장된 값과 다를 경우, 로그인할 수 없습니다.
	 * 
	 * 로그인이 성공하면 lastLogin 값을 갱신합니다.
	 */
	public synchronized boolean login(String username, String password) throws Exception {
        File userFile = new File(username + ".dat");

        if (!userFile.exists()) return false;

        Properties props = new Properties();
        try (FileReader fr = new FileReader(userFile)) {
            props.load(fr);
        }

        String salt = props.getProperty("salt");
        String storedHash = props.getProperty("passwordHash");

        String tempHash = GetHashedPwd(password, salt);
        
        boolean success = tempHash.equals(storedHash);
        
        if (success) {
            props.setProperty("lastLogin", LocalDateTime.now().toString());
            try (PrintWriter pw = new PrintWriter(userFile)) {
                props.store(pw, "User data");
            }
        }

        return success;
    }
}
