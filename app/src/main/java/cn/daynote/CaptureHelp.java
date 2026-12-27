package cn.daynote;

import java.util.Locale;

/** Hints only. Brand does not tell us which ROM or protection is enabled. */
final class CaptureHelp {
 final String brand,keyword,path,detail;
 private CaptureHelp(String brand,String keyword,String path,String detail){
  this.brand=brand;this.keyword=keyword;this.path=path;this.detail=detail;
 }
 static CaptureHelp forDevice(String brand,String manufacturer){
  CaptureHelp match=lookup(brand);
  if(match==null)match=lookup(manufacturer);
  return match!=null?match:new CaptureHelp("安卓","屏幕共享","也可搜索「录屏保护」。",
   "有些系统只隐藏通知。若没有按应用设置的选项，请保留现有保护。");
 }
 static CaptureHelp lookup(String name){
  if(name==null)return null;
  switch(name.toLowerCase(Locale.ROOT).trim()){
   case "oppo":case "oneplus":
    return new CaptureHelp("OPPO / 一加","屏幕共享保护","设置 → 安全与隐私 → 屏幕共享保护",
     "部分版本在「隐私」里。打开受保护应用列表，查看刚才的应用（例如微信）。");
   case "realme":
    return new CaptureHelp("真我","屏幕共享保护","在设置中搜索，也可查看「隐私」。",
     "不同版本的选项不同。若只看到隐藏通知的开关，保持原样即可。");
   case "xiaomi":case "redmi":case "poco":
    return new CaptureHelp("小米 / Redmi / POCO","屏幕共享防护","设置 → 隐私与安全 → 安全 → 电诈防护 → 屏幕共享防护",
     "部分澎湃 OS 版本会模糊画面。若只有总开关，请保持开启。");
   case "iqoo":case "vivo":
    return new CaptureHelp("vivo / iQOO","屏幕共享保护","设置 → 隐私 → 智能隐私保护",
     "部分版本只提供「会议屏幕共享隐私保护」。它可能仅对会议生效，无需调整会议或通知选项。");
   case "honor":
    return new CaptureHelp("荣耀","屏幕共享保护","设置 → 安全 → 反诈防护",
     "部分 MagicOS 版本仅保护验证码和通知。若没有应用列表，请勿关闭反诈防护。");
   case "huawei":
    return new CaptureHelp("华为","屏幕共享","先查看原应用是否提示「该页面涉及隐私」。",
     "应用自身限制投屏时，系统可能没有可调整的选项。可先在普通页面测试。");
   case "samsung":
    return new CaptureHelp("三星","录屏","先查看原应用是否提示安全政策限制。",
     "部分应用禁止录制，录屏画质设置无法解除此类限制。可先在普通页面测试。");
   default:return null;
  }
 }
}
