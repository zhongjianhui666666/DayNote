package cn.daynote;

import java.io.*;
import java.net.*;
import java.util.*;
import org.json.*;
import static java.nio.charset.StandardCharsets.UTF_8;

final class Vision {
 final Provider provider;
 final String root,model;
 private final String key;
 Vision(Provider p,String root,String model,String key){
  provider=p;this.root=p.normalize(root);this.model=model.trim();
  if(key.isEmpty()&&!p.optional())throw new IllegalArgumentException("请填写 API Key");
  if(!key.matches("[!-~]{0,4096}"))throw new IllegalArgumentException("密钥含空格或无效字符");
  this.key=key;
 }
 Map<String,String> headers(){
  Map<String,String> h=new HashMap<>();
  if(!key.isEmpty())switch(provider.wire){
   case CLAUDE:h.put("x-api-key",key);h.put("anthropic-version","2023-06-01");break;
   case GEMINI:h.put("x-goog-api-key",key);break;
   case AZURE:h.put("api-key",key);break;
   default:h.put("Authorization","Bearer "+key);
  }
  return h;
 }
 static JSONObject obj(Object... kv)throws JSONException{
  JSONObject out=new JSONObject();
  for(int i=0;i<kv.length;i+=2)out.put((String)kv[i],kv[i+1]);
  return out;
 }
 static JSONArray arr(Object... items){
  JSONArray a=new JSONArray();for(Object x:items)a.put(x);return a;
 }
 static JSONArray user(Object content)throws JSONException{return arr(obj("role","user","content",content));}
 JSONObject body(String prompt,String jpg)throws JSONException{
  String m=provider.modelId(model);
  String url="data:image/jpeg;base64,"+jpg;
  JSONObject text=obj("type","text","text",prompt);
  switch(provider.wire){
   case RESP:return obj("model",m,"store",false,"input",user(arr(obj("type","input_text","text",prompt),obj("type","input_image","image_url",url))));
   case CLAUDE:return obj("model",m,"max_tokens",4096,"messages",user(arr(obj("type","image","source",obj("type","base64","media_type","image/jpeg","data",jpg)),text)));
   case GEMINI:return obj("contents",arr(obj("role","user","parts",arr(obj("inlineData",obj("mimeType","image/jpeg","data",jpg)),obj("text",prompt)))),
      "generationConfig",obj("responseMimeType","application/json"));
   case OLLAMA:return obj("model",m,"stream",false,"format","json","messages",arr(obj("role","user","content",prompt,"images",arr(jpg))));
   case DASH:return obj("model",m,"input",obj("messages",user(arr(obj("image",url),obj("text",prompt)))),"parameters",obj("result_format","message"));
   default:
    JSONObject req=obj("model",m,"messages",user(arr(text,obj("type","image_url","image_url",obj("url",url)))));
    if(provider==Provider.DEEP)req.put("thinking",obj("type","disabled")).put("response_format",obj("type","json_object"));
    return req;
  }
 }
 static String content(Object value)throws JSONException{
  if(value instanceof String)return ((String)value).trim();
  StringBuilder s=new StringBuilder();
  if(value instanceof JSONArray){
   JSONArray parts=(JSONArray)value;
   for(int i=0;i<parts.length();i++){
    JSONObject b=parts.optJSONObject(i);
    if(b!=null&&!b.optBoolean("thought")&&!b.optString("type").contains("thinking"))s.append(b.optString("text",""));
   }
  }
  return s.toString().trim();
 }
 String answer(JSONObject data)throws JSONException{
  switch(provider.wire){
   case RESP:
    JSONArray out=data.getJSONArray("output");
    for(int i=0;i<out.length();i++){
     JSONObject item=out.getJSONObject(i);
     if("message".equals(item.optString("type")))return content(item.get("content"));
    }
    return "";
   case GEMINI:return content(data.getJSONArray("candidates").getJSONObject(0).getJSONObject("content").get("parts"));
   case CLAUDE:return content(data.get("content"));
   case COHERE:case OLLAMA:return content(data.getJSONObject("message").get("content"));
   case DASH:data=data.getJSONObject("output");break;
   default:break;
  }
  return content(data.getJSONArray("choices").getJSONObject(0).getJSONObject("message").get("content"));
 }
 static JSONObject extract(String s)throws JSONException{
  int a=s.indexOf('{'),b=s.lastIndexOf('}');
  if(a<0||b<a)throw new JSONException("missing object");
  return new JSONObject(s.substring(a,b+1));
 }
 String generate(String prompt,String jpg)throws IOException{
  try{
   String m=provider.modelId(model);
   JSONObject response=request(provider.endpoint(root,m),body(prompt,jpg));
   String result=answer(response);
   if(result.isEmpty())throw new IOException("模型没有返回文字，请确认模型支持图片输入");
   return result;
  }catch(JSONException ex){throw new IOException("返回格式不匹配，请检查接口类型和模型");}
 }
 List<String> models()throws IOException{
  try{return modelNames(request(root+provider.listPath(),null));}
  catch(JSONException e){throw new IOException("未获取到模型列表，请手动填写模型 ID");}
 }
 static List<String> modelNames(JSONObject data)throws JSONException{
  JSONArray list=data.optJSONArray("data");
  if(list==null)list=data.getJSONArray("models");
  Set<String> names=new TreeSet<>();
  for(int i=0;i<list.length();i++){
   JSONObject j=list.optJSONObject(i);if(j==null)continue;
   String name=j.optString("id",j.optString("name","")).replaceFirst("^models/","");
   if(name.length()>0&&name.length()<=200&&!name.matches("(?s).*\\s.*"))names.add(name);
  }
  return new ArrayList<>(names);
 }
 static String error(int code){
  switch(code){
   case 400:case 422:return "请求不被支持，请检查密钥、模型 ID 和图片输入能力";
   case 401:return "密钥无效，请检查服务商和 API Key";
   case 402:return "账户余额不足，请检查服务商账户";
   case 403:return "没有访问权限，请检查密钥、地区和模型授权";
   case 404:case 405:return "接口或模型不存在，请检查地址和模型 ID";
   case 413:return "图片太大，请缩小选区";
   case 429:return "请求过多或额度已用完，请稍后再试";
   default:return "服务请求失败（"+code+"），请检查接口地址或稍后再试";
  }
 }
 JSONObject request(String target,JSONObject body)throws IOException,JSONException{
  HttpURLConnection c=(HttpURLConnection)new URL(target).openConnection();
  try{
   c.setUseCaches(false);c.setInstanceFollowRedirects(false);c.setConnectTimeout(15000);c.setReadTimeout(90000);
   for(Map.Entry<String,String> h:headers().entrySet())c.setRequestProperty(h.getKey(),h.getValue());
   c.setRequestProperty("Accept","application/json");
   if(body!=null){
    byte[] bytes=body.toString().getBytes(UTF_8);
    c.setRequestMethod("POST");c.setDoOutput(true);c.setFixedLengthStreamingMode(bytes.length);
    c.setRequestProperty("Content-Type","application/json");
    try(OutputStream stream=c.getOutputStream()){stream.write(bytes);}
   }
   int status=c.getResponseCode();
   if(status!=200)throw new IOException(error(status));
   try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
    byte[] buffer=new byte[8192];int n;
    while((n=in.read(buffer))!=-1){
     if(out.size()+n>4194304)throw new IOException("响应过大，请换用其他模型或手动填写模型 ID");
     out.write(buffer,0,n);
    }
    JSONObject data=new JSONObject(out.toString("UTF-8"));
    if(data.has("error")&&!data.isNull("error"))throw new IOException("服务商返回错误，请检查密钥、额度和模型权限");
    return data;
   }
  }catch(SocketTimeoutException e){throw new IOException("请求超时，请检查网络或换用更快的模型");}
  catch(javax.net.ssl.SSLException e){throw new IOException("无法建立安全连接，请检查服务地址与证书");}
  catch(UnknownHostException|ConnectException e){throw new IOException("无法连接服务，请检查网络和地址");}
  finally{c.disconnect();}
 }
}
