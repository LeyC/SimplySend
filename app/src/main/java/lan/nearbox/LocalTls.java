package lan.nearbox;

import java.io.*;
import java.net.InetAddress;
import java.math.BigInteger;
import java.security.*;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.spec.PKCS8EncodedKeySpec;
import java.nio.file.Files;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;
import javax.net.ssl.*;
import javax.security.auth.x500.X500Principal;

/** Per-install self-signed leaf, using platform JCA for keys, signing and TLS. */
final class LocalTls {
    final SSLContext context;
    final String fingerprint;
    private final SSLSocketFactory client;
    SSLSocket checkSocket(java.net.Socket socket,String host,int port)throws IOException{
        SSLSocket check=(SSLSocket)client.createSocket(socket,host,port,true);
        SSLParameters params=check.getSSLParameters();
        params.setEndpointIdentificationAlgorithm("HTTPS");check.setSSLParameters(params);
        return check;
    }
    private static byte[] concat(byte[]... parts)throws IOException{
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        for(byte[] p:parts)out.write(p);return out.toByteArray();
    }
    private static byte[] der(int t,byte[]... fields)throws IOException{
        byte[] v=concat(fields);int n=v.length;
        byte[] l=n<128?new byte[]{(byte)n}:n<256?new byte[]{(byte)129,(byte)n}:new byte[]{(byte)130,(byte)(n>>8),(byte)n};
        return concat(new byte[]{(byte)t},l,v);
    }
    private static byte[] seq(byte[]... a)throws IOException{return der(48,a);}
    private static byte[] time(long millis)throws IOException{
        SimpleDateFormat format=new SimpleDateFormat("yyyyMMddHHmmss'Z'",Locale.US);
        format.setTimeZone(TimeZone.getTimeZone("UTC"));
        return der(24,format.format(new Date(millis)).getBytes(StandardCharsets.US_ASCII));
    }
    private static X509Certificate parse(byte[] data)throws Exception{
        return (X509Certificate)CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(data));
    }
    LocalTls(File dir,String domain,InetAddress ip)throws Exception{
        File cert=new File(dir,"lan.crt"),keyFile=new File(dir,"lan.pk8");
        String subject=domain+".local";
        X509Certificate leaf=null;PrivateKey key=null;
        try{
            key=KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(Files.readAllBytes(keyFile.toPath())));
            X509Certificate existing=parse(Files.readAllBytes(cert.toPath()));
            existing.checkValidity();existing.verify(existing.getPublicKey());
            boolean host=false,addr=false;
            for(List<?> san:existing.getSubjectAlternativeNames()){
                if(subject.equals(san.get(1)))host=true;
                if(ip.getHostAddress().equals(san.get(1)))addr=true;
            }
            if(host&&addr)leaf=existing;
        }catch(Exception missing){leaf=null;}
        if(leaf==null){
            KeyPairGenerator generator=KeyPairGenerator.getInstance("RSA");generator.initialize(2048);
            KeyPair kp=generator.generateKeyPair();key=kp.getPrivate();
            byte[] name=new X500Principal("CN="+subject).getEncoded();
            byte[] algorithm=seq(der(6,new byte[]{42,(byte)134,72,(byte)134,(byte)247,13,1,1,11}),der(5));
            byte[] alt=seq(der(130,subject.getBytes(StandardCharsets.US_ASCII)),der(135,ip.getAddress()));
            byte[] extensions=der(163,seq(seq(der(6,new byte[]{85,29,17}),der(4,alt))));
            long now=System.currentTimeMillis();
            byte[] tbs=seq(der(160,der(2,new byte[]{2})),der(2,new BigInteger(150,new SecureRandom()).toByteArray()),
                algorithm,name,seq(time(now-86400000L),time(now+31536000000L)),name,kp.getPublic().getEncoded(),extensions);
            Signature signer=Signature.getInstance("SHA256withRSA");signer.initSign(key);signer.update(tbs);
            leaf=parse(seq(tbs,algorithm,der(3,new byte[]{0},signer.sign())));
            leaf.verify(kp.getPublic());
            Files.write(keyFile.toPath(),key.getEncoded());Files.write(cert.toPath(),leaf.getEncoded());
        }
        StringBuilder fp=new StringBuilder();
        for(byte b:MessageDigest.getInstance("SHA-256").digest(leaf.getEncoded()))fp.append(String.format(Locale.US,"%02X",b&255));
        fingerprint=fp.toString();
        KeyStore store=KeyStore.getInstance(KeyStore.getDefaultType());store.load(null,null);
        char[] pin="local".toCharArray();
        store.setKeyEntry("nearbox",key,pin,new java.security.cert.Certificate[]{leaf});
        KeyManagerFactory factory=KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());factory.init(store,pin);
        context=SSLContext.getInstance("TLS");context.init(factory.getKeyManagers(),null,new SecureRandom());
        // A separate trust store for this device's local startup check only.
        KeyStore roots=KeyStore.getInstance(KeyStore.getDefaultType());roots.load(null,null);
        roots.setCertificateEntry("device",leaf);
        TrustManagerFactory trust=TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        trust.init(roots);
        SSLContext check=SSLContext.getInstance("TLS");check.init(null,trust.getTrustManagers(),null);
        client=check.getSocketFactory();
    }
}
