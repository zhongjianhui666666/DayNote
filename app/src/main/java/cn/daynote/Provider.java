package cn.daynote;

import java.net.URI;
import java.util.*;

final class Provider {
 enum Wire {
  CHAT("Chat Completions","/chat/completions"), RESP("Responses","/responses"),
  CLAUDE("Anthropic Messages","/messages"), GEMINI("Gemini","/models"),
  OLLAMA("Ollama","/chat"), AZURE("Azure OpenAI","/chat/completions"),
  DASH("DashScope","/services/aigc/multimodal-generation/generation"),
  COHERE("Cohere v2","/chat");
  final String title,suffix;
  Wire(String t,String s){title=t;suffix=s;}
 }
 static final List<Provider> all=new ArrayList<>();
 final String id,name,base,model;
 final Wire wire;
 final boolean custom;
 private Provider(String id,String name,Wire wire,String host,String model){
  this.id=id;this.name=name;this.wire=wire;this.model=model;
  custom=host.isEmpty();base=custom?"":"https://"+host;all.add(this);
 }
 static final Provider DEEP=new Provider("deep","DeepSeek",Wire.CHAT,"api.deepseek.com","deepseek-flash");
 static {
  new Provider("qwen","通义千问 · 百炼",Wire.CHAT,"dashscope.aliyuncs.com/compatible-mode/v1","qwen3-vl-plus");
  new Provider("doubao","豆包 · 火山方舟",Wire.CHAT,"ark.cn-beijing.volces.com/api/v3","doubao-seed-2-2-turbo-261215");
  new Provider("glm","智谱 GLM",Wire.CHAT,"open.bigmodel.cn/api/paas/v4","glm-4.6v-flash");
  new Provider("kimi","Kimi · 月之暗面",Wire.CHAT,"api.moonshot.cn/v1","kimi-k2.5");
  new Provider("silicon","硅基流动",Wire.CHAT,"api.siliconflow.cn/v1","Qwen/Qwen3-VL-32B-Instruct");
  new Provider("tencent","腾讯混元",Wire.CHAT,"api.hunyuan.cloud.tencent.com/v1","hunyuan-vision");
  new Provider("baidu","百度千帆",Wire.CHAT,"qianfan.baidubce.com/v2","ernie-4.5-turbo-vl-preview");
  new Provider("dash","阿里云百炼 · 原生",Wire.DASH,"dashscope.aliyuncs.com/api/v1","qwen3-vl-plus");
  new Provider("openai","OpenAI",Wire.RESP,"api.openai.com/v1","gpt-5.4-mini");
  new Provider("gpt","OpenAI · Chat",Wire.CHAT,"api.openai.com/v1","gpt-5.4-mini");
  new Provider("google","Google Gemini",Wire.GEMINI,"generativelanguage.googleapis.com/v1beta","gemini-3.5-flash");
  new Provider("claude","Anthropic Claude",Wire.CLAUDE,"api.anthropic.com/v1","claude-sonnet-4-6");
  new Provider("router","OpenRouter",Wire.CHAT,"openrouter.ai/api/v1","openai/gpt-5.4-mini");
  new Provider("mistral","Mistral",Wire.CHAT,"api.mistral.ai/v1","mistral-small-latest");
  new Provider("grok","xAI · Grok",Wire.RESP,"api.x.ai/v1","grok-4.7");
  new Provider("cohere","Cohere",Wire.COHERE,"api.cohere.com/v2","command-a-vision-07-2025");
  new Provider("groq","Groq",Wire.CHAT,"api.groq.com/openai/v1","");
  new Provider("together","Together AI",Wire.CHAT,"api.together.ai/v1","");
  new Provider("ollama","Ollama Cloud",Wire.OLLAMA,"ollama.com/api","");
  for(Wire w:Wire.values())new Provider("custom_"+w.name(),"自定义 · "+w.title,w,"","");
 }
 static Provider find(String id){
  for(Provider p:all)if(p.id.equals(id))return p;
  throw new IllegalArgumentException("请选择识别服务");
 }
 String prefix(){return this==DEEP?"":id+".";}
 String normalize(String raw){
  String s=raw.trim().replaceFirst("/+$","");
  if(!custom&&!s.equals(base))throw new IllegalArgumentException("请使用预设地址");
  try{
   URI u=new URI(s);
   if(!"https".equals(u.getScheme())||u.getHost()==null||u.getRawUserInfo()!=null||
      u.getRawQuery()!=null||u.getRawFragment()!=null||u.getPort()==0||u.getPort()>65535||
      !u.normalize().equals(u)||Arrays.asList(u.getPath().split("/")).contains("..")||s.contains("%")||s.length()>512)throw new Exception();
  }catch(Exception e){throw new IllegalArgumentException("请填写 HTTPS 地址，不含密钥、查询参数或片段");}
  if(wire==Wire.GEMINI)s=s.replaceFirst("/models/[a-zA-Z0-9._-]+:generateContent$","");
  if(s.endsWith(wire.suffix))s=s.substring(0,s.length()-wire.suffix.length());
  return s;
 }
 String modelId(String value){
  String m=value.trim();
  if(wire==Wire.GEMINI)m=m.replaceFirst("^models/","");
  if(m.isEmpty()||m.length()>200||m.matches("(?s).*\\s.*")||
    wire==Wire.GEMINI&&!m.matches("[a-zA-Z0-9][a-zA-Z0-9_.-]*"))throw new IllegalArgumentException("请填写有效的模型 ID");
  return m;
 }
 String endpoint(String root,String m){
  return root+wire.suffix+(wire==Wire.GEMINI?"/"+modelId(m)+":generateContent":"");
 }
 String listPath(){return wire==Wire.OLLAMA?"/tags":"/models";}
 String hint(){
  switch(wire){
   case AZURE:return "https://资源名.openai.azure.com/openai/v1";
   case GEMINI:return "https://域名/v1beta";
   case OLLAMA:return "https://域名/api";
   case DASH:return "https://工作空间地址/api/v1";
   case COHERE:return "https://域名/v2";
   default:return "https://域名/v1";
  }
 }
 String display(String root){return custom?wire.title+" · "+URI.create(root).getAuthority():name;}
 boolean optional(){return custom&&(wire==Wire.OLLAMA||wire==Wire.CHAT);}
}
