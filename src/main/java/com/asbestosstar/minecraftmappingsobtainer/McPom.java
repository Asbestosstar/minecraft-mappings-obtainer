package com.asbestosstar.minecraftmappingsobtainer;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import org.jboss.dmr.ModelNode;

public class McPom {

	public int java_version;
	public List<Dep> deps = new ArrayList<Dep>();
	public String main_class;
	public String game_version;
	
	public McPom(String game_version,ModelNode node) {
		java_version=node.get("javaVersion").get("majorVersion").asInt();
		for(ModelNode sub:node.get("libraries").asList()) {
		String dep =	sub.get("downloads").get("name").asString();
		if(!dep.equals("undefined")) {
		System.out.println(dep);
		String[] split = dep.split(":");
		String enlance = sub.get("downloads").get("artifact").get("url").asString();
		String path = sub.get("downloads").get("artifact").get("path").asString();
		int size = sub.get("downloads").get("artifact").get("size").asInt();
		String sha1 = sub.get("downloads").get("artifact").get("sha1").asString();
		
		String group=split[0];
		//System.out.println(group);
		String artefact=split[1];
		//System.out.println(artefact);
		String vers=split[2];
		//System.out.println(vers);
		
		deps.add(new Dep(group,artefact,vers,enlance,size,path,sha1));
		}
		
		
		}
		main_class=node.get("mainClass").asString(); 
		this.game_version=game_version;
	}
	
	public String toString() {
		String primera = "<project xmlns=\"http://maven.apache.org/POM/4.0.0\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xsi:schemaLocation=\"http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd\">\n"
				+ "  <modelVersion>4.0.0</modelVersion>\n"
				+ "  <groupId>com.mojang</groupId>\n"
				+ "  <artifactId>minecraft</artifactId>\n"
				+ "  <version>";
		//anadir version
		
		
		String segundo = "</version>\n"
				+ " <build>\n"
				+ "  <plugins>\n"
				+ "    <plugin>\n"
				+ "      <artifactId>maven-jar-plugin</artifactId>\n"
				+ "      <version>2.4</version>\n"
				+ "      <configuration>\n"
				+ "        <archive>\n"
				+ "          <manifestEntries>\n"
				+ "		<mainClass>";
		
		//anadir main_class
		
		String trecero = "		</mainClass>\n"
				+ "          </manifestEntries>\n"
				+ "        </archive>\n"
				+ "      </configuration> \n"
				+ "    </plugin>\n"
				+ "  </plugins>\n"
				+ "</build>\n"
				+ " <properties>\n"
				+ " 	<maven.compiler.target>";
		
		//anadir java_version
		
String cuatro = "	</maven.compiler.target>\n"
		+ " 	 	<maven.compiler.source>";

//anadir java_version
		

String ajustado = "</maven.compiler.source>\n"
		+ " </properties>\n"
		+ " \n"
		+ "   <repositories>\n"
		+ "    <repository>\n"
		+ "      <id>Minecraft</id>\n"
		+ "      <name>Minecraft</name>\n"
		+ "      <url>https://libraries.minecraft.net</url>\n"
		+ "    </repository>\n"
		+ "    <repository>\n"
		+ "      <id>TLauncher</id>\n"
		+ "      <name>TLauncher</name>\n"
		+ "      <url>http://res.tlauncher.org</url>\n"
		+ "    </repository>  \n"
		+ "  </repositories>\n"
		+ " \n"
		+ "   <dependencies>";
		

StringBuilder lista_deps_fabrica = new StringBuilder();

for(Dep dep:deps) {
	lista_deps_fabrica.append("<dependency>\n");
	lista_deps_fabrica.append("<groupId>"+dep.groupID+"</groupId>\n");
	lista_deps_fabrica.append("<artifactId>"+dep.artefactID+"</artifactId>\n");
	lista_deps_fabrica.append("<version>"+dep.version+"</version>\n");
	lista_deps_fabrica.append("</dependency>\n");
}


String lista_deps = lista_deps_fabrica.toString();

String sexto = "   </dependencies>\n"
		+ "</project>";

return primera+this.game_version+segundo+this.main_class+trecero+this.java_version+cuatro+this.java_version+ajustado+lista_deps+sexto;
	}
	
	
	
	public class Dep{
		
		public String groupID;
		public String artefactID;
		public String version;
		public String url;
		public int size; 
		public String path;
		public String sha1;
		
		public Dep(String groupID,String artefactID,String version, String url, int size, String path,String sha1) {
			this.groupID=groupID;
			this.artefactID=artefactID;
			this.version=version;
			this.url=url;
			this.size=size;
			this.path=path;
			this.sha1=sha1;
		}
		
	}
	
	
    /**
     * Returns the default Maven local repository directory.
     *
     * @return The default Maven local repository directory as a File object.
     */
    public static File getDefaultMavenDependenciesDirectory() {
        // Get the user's home directory
        String userHome = System.getProperty("user.home");

        // Construct the default Maven local repository path
        File mavenRepoDir = new File(userHome, ".m2/repository/");

        return mavenRepoDir;
    }
	
	
	
	
}
