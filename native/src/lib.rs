use jni::{JNIEnv, objects::{JClass,JString},sys::{jint,jstring}};
use libadb::{Connection,ConnectionConfig,Feature,HostBanner,TokioTcp};
use libadb::keys::{store,KeyName,rsa::rand_core::OsRng};
use libadb::tls::{TlsIdentity,TlsClientConfig};
use libadb::transport::tls::MaybeTls;
use std::{path::Path,time::Duration};
type E=Box<dyn std::error::Error>;
async fn run(dir:&str,host:&str,port:u16,code:&str,action:i32)->Result<String,E>{
 std::fs::create_dir_all(dir)?;
 let key=store::load_or_generate(Path::new(dir),&mut OsRng,KeyName::new("APEX@local")?)?;
 let identity=TlsIdentity::from_key(&key,&mut OsRng)?;
 let tls=TlsClientConfig::adb(&identity)?;
 let ip:std::net::Ipv4Addr=host.parse().map_err(|_|"Invalid local IPv4 address")?;
 let socket=tokio::time::timeout(Duration::from_secs(5),tokio::net::TcpStream::connect((ip,port))).await.map_err(|_|"TCP connection timed out: check the current debugging IP and port")?.map_err(|e|format!("TCP connection: {e}"))?;
 socket.set_nodelay(true)?;
 let mut transport=MaybeTls::plain(TokioTcp::new(socket));
 if action==0 {
   if code.len()!=6 || !code.bytes().all(|x|x.is_ascii_digit()){return Err("Enter six digit code".into());}
   tokio::time::timeout(Duration::from_secs(12),libadb::pairing::pair(&mut transport,&tls,&key,code,&mut OsRng)).await.map_err(|_|"Pairing timed out: keep the pairing dialog open")?.map_err(|e|format!("Pairing handshake: {e}"))?;
   return Ok("Paired. Enter the separate connection port.".into())
 }
 let mut conn=tokio::time::timeout(Duration::from_secs(10),Connection::connect_tls(transport,key,HostBanner::Features(&[Feature::ShellV2]),ConnectionConfig::new(),&tls)).await.map_err(|_|"ADB authentication timed out: check pairing and use the connection port")?.map_err(|e|format!("ADB authentication: {e}"))?;
 let layer_command;
 let command=match action {
  1=>"cmd game list-modes com.krafton.bgmilite; cmd game list-configs com.krafton.bgmilite",
  2=>"cmd game mode performance com.krafton.bgmilite && cmd game list-modes com.krafton.bgmilite",
  3=>"cmd game mode standard com.krafton.bgmilite && cmd game list-modes com.krafton.bgmilite",
  4=>"cmd game mode battery com.krafton.bgmilite && cmd game list-modes com.krafton.bgmilite",
  7=> "id",
  5=> "dumpsys SurfaceFlinger --list",
  6=> { if !code.contains("com.krafton.bgmilite") || code.len()>512 || code.contains('\n') || code.contains('\r') {return Err("Invalid game layer".into());} layer_command=format!("dumpsys SurfaceFlinger --latency '{}'",code.replace("\'","'\\\''")); &layer_command },
  _=>return Err("Unknown action".into())
 };
 let mut rx=vec![0;65536];
 let out=libadb::shell::v2::exec(&mut conn,command,&mut rx).await?;
 if out.exit_code!=0{return Err(format!("Shell exit {}: {}",out.exit_code,String::from_utf8_lossy(&out.stderr)).into());}
 Ok(format!("{}{}",String::from_utf8_lossy(&out.stdout),String::from_utf8_lossy(&out.stderr)))
}
#[no_mangle]
pub extern "system" fn Java_com_apex_launcher_MainActivity_execute(mut env:JNIEnv,_class:JClass,dir:JString,host:JString,port:jint,code:JString,action:jint)->jstring{
 let result=(||->Result<String,E>{
 if !(1..=65535).contains(&port){return Err("Invalid port".into())}
 let dir:String=env.get_string(&dir)?.into();
 let host:String=env.get_string(&host)?.into();
 let code:String=env.get_string(&code)?.into();
 let rt=tokio::runtime::Builder::new_current_thread().enable_all().build()?;
 rt.block_on(async{tokio::time::timeout(Duration::from_secs(35),run(&dir,&host,port as u16,&code,action)).await?})
 })();
 let s=match result{Ok(v)=>format!("OK\n{v}"),Err(e)=>format!("ERROR\n{e}")};
 env.new_string(s).map(|v|v.into_raw()).unwrap_or(std::ptr::null_mut())
}
