package service;
import exception.AIServiceException;
import java.net.*;
import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

/** Sends Gemini requests and logs successful replies without external JSON libraries. */
public class AIHelper {
    /** Sends an AI request, parses the response and logs the recommendation. */
    public String ask(String prompt) throws AIServiceException {
        HttpURLConnection connection = null;
        try {
            String key = "";
            for (String line : Files.readAllLines(Path.of("config.txt"), StandardCharsets.UTF_8)) {
                line = line.replace("\uFEFF", "").trim();
                if (line.startsWith("AI_API_KEY=")) key = line.substring(11).trim();
            }
            if (key.isBlank() || key.equals("YOUR_API_KEY")) throw new AIServiceException("AI API key is not configured in config.txt.");
            connection = (HttpURLConnection) URI.create("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.1-flash-lite:generateContent").toURL().openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(20000);
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setRequestProperty("x-goog-api-key", key);
            connection.setDoOutput(true);
            String body = "{\"contents\":[{\"parts\":[{\"text\":\"" + escape(prompt) + "\"}]}]}";
            try (OutputStream stream = connection.getOutputStream()) { stream.write(body.getBytes(StandardCharsets.UTF_8)); }
            int status = connection.getResponseCode();
            if (status < 200 || status >= 300) throw new AIServiceException("AI provider returned HTTP " + status + ". Please try again later.");
            String reply;
            try (InputStream stream = connection.getInputStream()) { reply = parse(new String(stream.readAllBytes(), StandardCharsets.UTF_8)); }
            log(reply);
            return reply;
        } catch (NoSuchFileException e) { throw new AIServiceException("Missing config.txt. Configure the AI API key first."); }
        catch (IOException e) { throw new AIServiceException("AI connection or log storage failed. Please try again later."); }
        catch (IllegalArgumentException e) { throw new AIServiceException("AI provider returned an unreadable reply."); }
        finally { if (connection != null) connection.disconnect(); }
    }
    /** Escapes special characters for JSON processing. */
    private static String escape(String s) {
        StringBuilder b = new StringBuilder();
        for (int i=0;i<s.length();i++) {
            char c=s.charAt(i);
            if(c=='"'||c=='\\') b.append('\\').append(c);
            else if(c<32) b.append(String.format("\\u%04x",(int)c));
            else b.append(c);
        }
        return b.toString();
    }
    /** Appends timestamped AI recommendations to the text log. */
    private static synchronized void log(String reply) throws IOException {
        Files.createDirectories(Path.of("data"));
        Files.writeString(Path.of("data/ai_log.txt"), LocalDateTime.now()+" | "+escape(reply)+System.lineSeparator(), StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }
    /** Reads only visible text parts from the first candidate. */
    static String parse(String json) throws AIServiceException {
        try {
            String candidates = field(json,"candidates");
            int start = ws(candidates,1);
            String candidate = candidates.substring(start,end(candidates,start));
            String parts = field(field(candidate,"content"),"parts");
            StringBuilder result=new StringBuilder();
            int i=ws(parts,1);
            while(parts.charAt(i)!=']') {
                int j=end(parts,i); String part=parts.substring(i,j);
                String thought=optional(part,"thought"); String text=optional(part,"text");
                if(!"true".equals(thought) && text!=null) result.append(decode(text));
                i=ws(parts,j); if(parts.charAt(i)==',') i=ws(parts,i+1); else if(parts.charAt(i)!=']') throw new IllegalArgumentException();
            }
            if(result.toString().isBlank()) throw new IllegalArgumentException();
            return result.toString();
        } catch(RuntimeException e) { throw new AIServiceException("Gemini returned no readable advice."); }
    }
    private static int ws(String s,int i) { while(i<s.length()&&Character.isWhitespace(s.charAt(i))) i++; return i; }
    /** Identifies the end position of a JSON value. */
    private static int end(String s,int i) {
        char c=s.charAt(i);
        if(c=='"') { for(int j=i+1;j<s.length();j++) { if(s.charAt(j)=='\\') j++; else if(s.charAt(j)=='"') return j+1; } throw new IllegalArgumentException(); }
        if(c=='{'||c=='[') { char close=c=='{'?'}':']'; int j=i+1; while(j<s.length()) { char x=s.charAt(j); if(x==close) return j+1; if(x=='"'||x=='{'||x=='[') j=end(s,j); else j++; } throw new IllegalArgumentException(); }
        int j=i; while(j<s.length()&&",]} \r\n\t".indexOf(s.charAt(j))<0) j++; if(j==i) throw new IllegalArgumentException(); return j;
    }
    private static String field(String s,String name) { String v=optional(s,name); if(v==null) throw new IllegalArgumentException(); return v; }
    /** Retrieves an optional field from a JSON object. */
    private static String optional(String s,String name) {
        int i=ws(s,0); if(s.charAt(i)!='{') throw new IllegalArgumentException(); i=ws(s,i+1);
        while(s.charAt(i)!='}') { int j=end(s,i); String key=decode(s.substring(i,j)); i=ws(s,j); if(s.charAt(i++)!=':') throw new IllegalArgumentException(); i=ws(s,i); j=end(s,i); if(key.equals(name)) return s.substring(i,j); i=ws(s,j); if(s.charAt(i)==',') i=ws(s,i+1); else if(s.charAt(i)!='}') throw new IllegalArgumentException(); }
        return null;
    }
    /** Decodes escaped characters in a JSON string. */
    private static String decode(String s) {
        if(s.charAt(0)!='"'||s.charAt(s.length()-1)!='"') throw new IllegalArgumentException(); StringBuilder b=new StringBuilder();
        for(int i=1;i<s.length()-1;i++) { char c=s.charAt(i); if(c!='\\') { b.append(c); continue; } c=s.charAt(++i); switch(c) { case 'n': b.append('\n'); break; case 'r': b.append('\r'); break; case 't': b.append('\t'); break; case 'b': b.append('\b'); break; case 'f': b.append('\f'); break; case '"': case '\\': case '/': b.append(c); break; case 'u': b.append((char)Integer.parseInt(s.substring(i+1,i+5),16)); i+=4; break; default: throw new IllegalArgumentException(); } } return b.toString();
    }
}
