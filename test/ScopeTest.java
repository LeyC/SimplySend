package lan.nearbox;

import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
public class ScopeTest {
    private PhoneState phone;
    private PhoneState reopen(){return new PhoneState(RuntimeEnvironment.getApplication());}
    @Before public void reset(){phone=reopen();phone.clearPhoneHistory();}

    @Test public void identicalRowsDoNotGiveLegacyRecordsAnOwner() throws Exception {
        String row="12:00 same.txt";
        phone.put("history",row);
        phone.put(HistoryProvider.INDEX,new JSONArray().put(new JSONObject().put("row",row)).toString());
        phone.record("A",row,null,null);
        phone.record("B",row,null,null);
        assertEquals(row,reopen().webHistory("A",false));
        assertEquals("",phone.webHistory("B",true));
        assertEquals(row+"\n"+row,reopen().get("history"));
        assertEquals("",phone.webHistory("B",false));
        assertEquals("",phone.webHistory("A",true));
        assertEquals(row,reopen().get("history"));
        assertEquals("",phone.webHistory("A",false));
    }

    @Test public void malformedOrMisalignedIndexStaysPhoneOnly() throws Exception {
        phone.put("history","old");
        phone.put(HistoryProvider.INDEX,"[invalid");
        assertEquals("",phone.webHistory("A",true));
        assertEquals("old",phone.get("history"));
        phone.put(HistoryProvider.INDEX,"[{\"scope\":\"A\",\"row\":\"different\"}]");
        assertEquals("",phone.webHistory("A",false));
        phone.record("A","folder",null,null);
        assertEquals("folder",phone.webHistory("A",false));
        assertNull(HistoryProvider.link(new JSONArray(phone.get(HistoryProvider.INDEX)).getJSONObject(0),"folder"));
        assertEquals("",phone.webHistory("",true));
        assertEquals("",phone.webHistory("A",true));
        assertEquals("old",phone.get("history"));
    }

    @Test public void logLimitKeepsBothIndexesAligned() throws Exception {
        PhoneState other=reopen();
        for(int i=0;i<113;i++)(i%2==0?phone:other).record(i%2==0?"A":"B","item"+i,null,null);
        assertEquals(100,phone.get("history").split("\n").length);
        assertEquals(100,new JSONArray(phone.get(HistoryProvider.INDEX)).length());
        assertEquals(50,phone.webHistory("A",false).split("\n").length);
        String b=other.webHistory("B",false);
        assertTrue(b.startsWith("item111\n")&&b.endsWith("\nitem13"));
        phone.webHistory("A",true);
        assertEquals(b,other.get("history"));
        assertEquals(b,phone.webHistory("B",false));
        assertEquals(50,new JSONArray(other.get(HistoryProvider.INDEX)).length());
    }

    private String request(ShareServer server,String scope,boolean clear,int expected)throws Exception{
        try(Socket socket=new Socket("127.0.0.1",server.port())){
            socket.setSoTimeout(5000);
            String http="POST /history HTTP/1.1\r\nHost: "+server.host+"\r\nContent-Length: 0\r\n"+
                "X-Key: test-session\r\nX-Id: root\r\nX-Scope: "+scope+"\r\n"+
                (clear?"X-Action: clear\r\n":"")+"Connection: close\r\n\r\n";
            socket.getOutputStream().write(http.getBytes(StandardCharsets.UTF_8));
            String raw=new String(socket.getInputStream().readAllBytes(),StandardCharsets.UTF_8);
            assertTrue(raw,raw.startsWith("HTTP/1.1 "+expected+" "));
            return expected==200?new JSONObject(raw.substring(raw.indexOf("\r\n\r\n")+4)).getString("text"):"";
        }
    }

    @Test public void serverChoosesRootAndRejectsReadOnlyClear() throws Exception {
        try(ShareServer server=new ShareServer(InetAddress.getByName("127.0.0.1"),8,new Fixture(),new HashMap<>(),0,null,phone)){
            phone.record("other","other-folder",null,null);
            phone.record(server.scope,"current",null,null);
            server.start();
            request(server,"other",false,401);
            server.devices.put("test-session","127.0.0.1");
            server.readOnly=true;
            assertEquals("current",request(server,"other",false,200));
            request(server,"other",true,403);
            assertEquals("current",phone.webHistory(server.scope,false));
            server.readOnly=false;
            assertEquals("",request(server,"other",true,200));
            assertEquals("other-folder",phone.get("history"));
        }
    }
}
