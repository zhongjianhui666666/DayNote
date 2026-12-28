package cn.daynote;

import java.io.*;
import java.net.*;
import java.util.*;
import org.json.*;
import static java.nio.charset.StandardCharsets.UTF_8;
import static cn.daynote.Vision.*;

public class VisionChecks {
 // Installed in this test JVM only. Intercept HTTPS before any network activity.
 static Stub last;
 static int status=200;
 static String fixture;
 static final String DATA="dGVzdA==",KEY="demo-not-a-real-key";
 static class Stub extends HttpURLConnection {
  ByteArrayOutputStream out=new ByteArrayOutputStream();
  Stub(URL url){super(url);}
  public void connect(){}
  public boolean usingProxy(){return false;}
  public void disconnect(){}
  public OutputStream getOutputStream(){return out;}
  public int getResponseCode(){return status;}
  public InputStream getInputStream(){return new ByteArrayInputStream(fixture.getBytes(UTF_8));}
 }
 static JSONObject reply(Provider p,String text)throws Exception{
  JSONObject block=obj("type","text","text",text);
  switch(p.wire){
   case GEMINI:return obj("candidates",arr(obj("content",obj("parts",arr(obj("thought",true,"text","ignore"),block)))));
   case CLAUDE:return obj("content",arr(obj("type","thinking","thinking","ignore"),block));
   case RESP:return obj("output",arr(obj("type","reasoning"),obj("type","message","content",arr(obj("type","output_text","text",text)))));
   case COHERE:return obj("message",obj("content",arr(block)));
   case OLLAMA:return obj("message",obj("content",text));
   case DASH:return obj("output",obj("choices",arr(obj("message",obj("content",arr(block))))));
   default:return obj("choices",arr(obj("message",obj("content",text))));
  }
 }
 static void check(Provider p)throws Exception{
  String root=p.custom?"https://unit.example/v1":p.base;
  String model=p.model.isEmpty()?"vision-1":p.model;
  Vision client=new Vision(p,root,model,KEY);
  String result="```json\n{\"events\":[{\"title\":\"开会\",\"start\":\"2027-03-01T13:00\"}]}\n```";
  fixture=reply(p,result).toString();
  List<Event> decoded=AI.parse(extract(client.generate("提取",DATA)).toString());
  assert decoded.get(0).title.equals("开会");
  java.time.LocalDateTime expected=java.time.LocalDateTime.parse("2027-03-01T13:00");
  assert Services.matches(decoded,expected);
  assert !Services.matches(decoded,expected.plusMinutes(15));
  assert !Services.matches(decoded,expected.plusDays(1));
  decoded.get(0).undated=true;
  assert !Services.matches(decoded,expected);
  assert !last.getInstanceFollowRedirects();
  assert last.getRequestMethod().equals("POST");
  assert last.getURL().toString().equals(p.endpoint(root,model));
  assert !last.getURL().toString().contains(KEY);
  String body=last.out.toString("UTF-8");
  assert !body.contains(KEY)&&body.contains(DATA)&&body.contains("提取");
  JSONObject req=new JSONObject(body);
  if(p.wire!=Provider.Wire.GEMINI)assert req.getString("model").equals(model);
  if(p!=Provider.DEEP)assert !req.has("thinking")&&!req.has("response_format");
  if(p.custom)assert p.normalize(last.getURL().toString()).equals(root);
  String image="data:image/jpeg;base64,"+DATA;
  String header="Authorization",value="Bearer "+KEY;
  switch(p.wire){
   case CLAUDE:
    header="x-api-key";value=KEY;
    assert last.getRequestProperty("anthropic-version").equals("2023-06-01");
    assert req.getJSONArray("messages").getJSONObject(0).getJSONArray("content").getJSONObject(0).getJSONObject("source").getString("data").equals(DATA);break;
   case GEMINI:
    header="x-goog-api-key";value=KEY;
    assert last.getURL().getPath().endsWith("/models/"+model+":generateContent");
    assert req.getJSONArray("contents").getJSONObject(0).getJSONArray("parts").getJSONObject(0).getJSONObject("inlineData").getString("data").equals(DATA);break;
   case RESP:
    assert !req.getBoolean("store");
    assert req.getJSONArray("input").getJSONObject(0).getJSONArray("content").getJSONObject(1).getString("image_url").equals(image);break;
   case OLLAMA:
    assert !req.getBoolean("stream");
    assert req.getJSONArray("messages").getJSONObject(0).getJSONArray("images").getString(0).equals(DATA);break;
   case DASH:
    assert req.getJSONObject("input").getJSONArray("messages").getJSONObject(0).getJSONArray("content").getJSONObject(0).getString("image").equals(image);break;
   case AZURE:header="api-key";value=KEY;
   default:assert req.getJSONArray("messages").getJSONObject(0).getJSONArray("content").getJSONObject(1).getJSONObject("image_url").getString("url").equals(image);
  }
  assert value.equals(last.getRequestProperty(header));
  if(!header.equals("Authorization"))assert last.getRequestProperty("Authorization")==null;
  fixture="{\"data\":[{\"id\":\"abc\"},{\"id\":\"abc\"}]}";
  assert client.models().equals(Collections.singletonList("abc"));
  assert last.getRequestMethod().equals("GET")&&last.getURL().toString().equals(root+p.listPath());
 }
 public static void main(String[] args)throws Exception{
  URL.setURLStreamHandlerFactory(protocol->protocol.equals("https")?new URLStreamHandler(){
   protected URLConnection openConnection(URL url){return last=new Stub(url);}
  }:null);
  Set<String> ids=new HashSet<>();
  for(Provider p:Provider.all){assert ids.add(p.id);check(p);}
  assert modelNames(obj("models",arr(obj("name","models/gemini"),obj("name","llama:7b")))).equals(Arrays.asList("gemini","llama:7b"));
  Provider p=Provider.find("custom_CHAT");
  for(String url:new String[]{"http://test.example","https://key@test.example/v1","https://test.example/v1?key=secret","https://test.example/#x","https://bad host","https://host/../v1"}){
   try{p.normalize(url);throw new AssertionError(url);}catch(IllegalArgumentException ok){}
  }
  assert new Vision(p,"https://example.org/v1","demo","").headers().isEmpty();
  try{new Vision(Provider.DEEP,"https://example.org/v1","demo",KEY);throw new AssertionError();}catch(IllegalArgumentException ok){}
  Vision client=new Vision(Provider.DEEP,Provider.DEEP.base,Provider.DEEP.model,KEY);
  for(int n:new int[]{302,400,401,402,403,404,413,429,500,200}){
   status=n;fixture="not JSON "+KEY;
   try{client.generate("test",DATA);throw new AssertionError();}catch(IOException ok){assert !ok.getMessage().contains(KEY);}
  }
  System.out.println("Passed: "+ids.size()+" profiles, "+Provider.Wire.values().length+" protocols, URL, model lists and error handling");
 }
}
