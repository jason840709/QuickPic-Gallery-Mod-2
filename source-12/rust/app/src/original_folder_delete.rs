//! Direct port of 11.0.29 maintenance FolderDelete.safeForSaf/raw.
//! Android grant selection, metadata cleanup and result UI stay at their original seams.
use jni::{JNIEnv,objects::{JClass,JObject,JString,JThrowable},sys::{jboolean,JNI_FALSE}};
use std::{fs,io,path::{Path,PathBuf}};

enum Failure { Cancelled, Io(io::Error), Java }
impl From<io::Error> for Failure { fn from(error:io::Error)->Self {Self::Io(error)} }
fn continuing(env:&mut JNIEnv<'_>,dialog:&JObject<'_>)->Result<(),Failure> {
    match env.call_method(dialog,"isShowing","()Z",&[]).and_then(|v|v.z()) {
        Ok(true)=>Ok(()),Ok(false)=>Err(Failure::Cancelled),Err(_)=>Err(Failure::Java),
    }
}
fn absolute(path:&Path)->io::Result<PathBuf> {if path.is_absolute(){Ok(path.into())}else{Ok(std::env::current_dir()?.join(path))}}
fn children(path:&Path)->io::Result<Vec<PathBuf>> {
    // File.listFiles snapshots the directory before child deletion starts.
    fs::read_dir(path)?.map(|entry|entry.map(|value|value.path())).collect()
}
fn safe(env:&mut JNIEnv<'_>,dialog:&JObject<'_>,path:&Path)->Result<bool,Failure> {
    continuing(env,dialog)?;
    if !path.is_dir(){return Ok(false)}
    let canonical=fs::canonicalize(path)?;
    if absolute(path)?!=canonical{return Ok(false)}
    let entries=match children(path){Ok(v)=>v,Err(_)=>return Ok(false)};
    for child in entries {
        continuing(env,dialog)?;
        if child.is_dir() && !safe(env,dialog,&child)? {return Ok(false)}
    }
    Ok(true)
}
fn raw(env:&mut JNIEnv<'_>,dialog:&JObject<'_>,path:&Path,boundary:&Path)->Result<(),Failure> {
    continuing(env,dialog)?;
    let metadata=fs::symlink_metadata(path)?;
    if metadata.file_type().is_symlink(){fs::remove_file(path)?;return Ok(())}
    let canonical=fs::canonicalize(path)?;
    if !canonical.starts_with(boundary){return Err(io::Error::other("Path left selected folder").into())}
    if metadata.is_dir(){for child in children(path)? {raw(env,dialog,&child,boundary)?;}fs::remove_dir(path)?;}
    else{fs::remove_file(path)?;}
    Ok(())
}
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_RustFileOps_nativeOriginalTree(
    mut env:JNIEnv<'_>,_:JClass<'_>,dialog:JObject<'_>,path:JString<'_>,boundary:JString<'_>,inspect:jboolean,
)->jboolean {
    let path:String=match env.get_string(&path){Ok(v)=>v.into(),Err(_)=>return JNI_FALSE};
    let result=if inspect!=0 {safe(&mut env,&dialog,Path::new(&path))}else{
        let root:String=match env.get_string(&boundary){Ok(v)=>v.into(),Err(_)=>return JNI_FALSE};
        raw(&mut env,&dialog,Path::new(&path),Path::new(&root)).map(|()|true)
    };
    match result {
        Ok(value)=>u8::from(value),
        Err(Failure::Cancelled)=>{
            if let Ok(exception)=env.new_object("com/alensw/jni/FolderDelete$Cancelled","()V",&[]){let _=env.throw(JThrowable::from(exception));}JNI_FALSE
        },
        Err(Failure::Io(error))=>{let _=env.throw_new("java/io/IOException",error.to_string());JNI_FALSE},
        Err(Failure::Java)=>JNI_FALSE,
    }
}
