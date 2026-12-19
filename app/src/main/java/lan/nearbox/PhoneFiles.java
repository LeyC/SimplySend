package lan.nearbox;

import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import android.webkit.MimeTypeMap;
import java.io.*;
import java.util.*;
import lan.nearbox.ShareServer.Entry;

final class PhoneFiles implements ShareServer.Storage {
    static final String LOCAL="com.android.externalstorage.documents";
    private final ContentResolver cr;
    private final Uri tree;
    private final String base;
    private static final String[] COLS={Document.COLUMN_DOCUMENT_ID,Document.COLUMN_DISPLAY_NAME,
        Document.COLUMN_MIME_TYPE,Document.COLUMN_SIZE,Document.COLUMN_LAST_MODIFIED};
    PhoneFiles(Context ctx,Uri tree){
        if(!LOCAL.equals(tree.getAuthority()))throw new IllegalArgumentException();
        cr=ctx.getContentResolver();this.tree=tree;base=DocumentsContract.getTreeDocumentId(tree);
    }
    String sourceTree(){return tree.toString();}
    Uri uri(String id) throws IOException {
        if(!id.equals(base) && !id.startsWith(base+(base.endsWith(":")?"":"/")))throw new IOException();
        return DocumentsContract.buildDocumentUriUsingTree(tree,id);
    }
    private Entry item(Cursor c) throws IOException {
        String id=c.getString(0); uri(id);
        return new Entry(id,c.getString(1),Document.MIME_TYPE_DIR.equals(c.getString(2)),
            c.isNull(3)?-1:c.getLong(3),c.getLong(4));
    }
    private Entry one(Uri doc) throws IOException{
        try(Cursor c=cr.query(doc,COLS,null,null,null)){
            if(c==null || !c.moveToFirst())throw new IOException();
            return item(c);
        }
    }
    public Entry root() throws IOException {return one(uri(base));}
    public Entry stat(Entry e) throws IOException {return one(uri(e.id));}
    public List<Entry> list(Entry p) throws IOException {
        Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(tree,p.id);
        ArrayList<Entry> rows=new ArrayList<>();
        try(Cursor c=cr.query(children,COLS,null,null,null)){
            if(c==null)throw new IOException();
            while(c.moveToNext())rows.add(item(c));
        }
        return rows;
    }
    public synchronized Entry create(Entry p,String name,boolean dir) throws IOException {
        String ext=name.substring(name.lastIndexOf('.')+1).toLowerCase(Locale.ROOT);
        String mime=name.lastIndexOf('.')>0?MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext):null;
        // The system ExternalStorageProvider allocates a unique name on collision.
        Uri doc=DocumentsContract.createDocument(cr,uri(p.id),dir?Document.MIME_TYPE_DIR:
            (mime==null?"application/octet-stream":mime),name);
        if(doc==null)throw new IOException();
        return one(doc);
    }
    public InputStream read(Entry e) throws IOException {
        InputStream in=cr.openInputStream(uri(e.id));
        if(in==null)throw new IOException();return in;
    }
    public OutputStream write(Entry e) throws IOException {
        OutputStream out=cr.openOutputStream(uri(e.id),"w");
        if(out==null)throw new IOException();return out;
    }
    public void discard(Entry e) throws IOException {
        if(!DocumentsContract.deleteDocument(cr,uri(e.id)))throw new IOException();
    }
    public long[] space(Entry e){
        if(!base.startsWith("primary:"))return new long[]{0,0};
        File d=android.os.Environment.getExternalStorageDirectory();
        return new long[]{d.getTotalSpace(),d.getUsableSpace()};
    }
    public OutputStream append(Entry e)throws IOException{
        OutputStream out=cr.openOutputStream(uri(e.id),"wa");
        if(out==null)throw new IOException();return out;
    }
    public synchronized Entry relocate(Entry e,Entry parent,Entry into,String name)throws IOException{
        if(e.id.equals(base))throw new IOException();
        Uri result=parent.id.equals(into.id)?DocumentsContract.renameDocument(cr,uri(e.id),name):
            DocumentsContract.moveDocument(cr,uri(e.id),uri(parent.id),uri(into.id));
        if(result==null)throw new IOException();
        return one(result);
    }
}
