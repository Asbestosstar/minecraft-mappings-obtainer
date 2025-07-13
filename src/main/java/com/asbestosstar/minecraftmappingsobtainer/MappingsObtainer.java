package com.asbestosstar.minecraftmappingsobtainer;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

import org.jboss.dmr.ModelNode;
import org.jboss.logging.Logger;

import com.asbestosstar.assistmerger.AssistMerger;
import com.asbestosstar.assistremapper.Mappings;
import com.asbestosstar.assistremapper.mappings.CSRG;
import com.asbestosstar.assistremapper.mappings.ClassesCSRG;
import com.asbestosstar.assistremapper.mappings.DynamicMappingsTXT;
import com.asbestosstar.assistremapper.mappings.M3LMappings;
import com.asbestosstar.assistremapper.mappings.MCPCSVNewer;
import com.asbestosstar.assistremapper.mappings.PDMEMappings;
import com.asbestosstar.assistremapper.mappings.Proguard;
import com.asbestosstar.assistremapper.mappings.SRG;
import com.asbestosstar.assistremapper.mappings.TSRG;
import com.asbestosstar.assistremapper.mappings.TSRG2;
import com.asbestosstar.assistremapper.mappings.Tiny;
import com.asbestosstar.assistremapper.mappings.TinyV2;

public class MappingsObtainer {

	public Map<String, Mappings> input = new HashMap<String, Mappings>();
	public String version;
	public boolean is_snapshot;
	public InputStream game_jar; // Soon need to make both client and server especially for older versions
	public Logger logger = Logger.getLogger("minecraft-mappings-obtainer", "MappingsObtainer");
	public MinecraftSide side;
	
	
	/**
	 * The Version JSON. May be null. So use getVersionJSON() to make sure its not
	 */
	public ModelNode version_json;

	/**
	 * The Version Maven Pom. May be null. So use getPom() to make sure its not
	 */
	public McPom pom;

	/**
	 * The Minecraft Version String
	 *
	 * @param version
	 * @param side    The side. For 1.3+ common use CLIENT or COMMON_1_3
	 */
	public MappingsObtainer(String version, MinecraftSide side) {
		this.version = version;
		this.side = side;
		is_snapshot = getIsSnapShot();
		game_jar = getGameInputStream();
		this.getInput();
	}

	public ModelNode getVersionJSON() {
		if(this.version_json!=null) {
			return this.version_json;
		}
		try {
			ModelNode launcher_manifest = ModelNode.fromJSONStream(MappingsObtainerUtils
					.getFileInputStream("https://launchermeta.mojang.com/mc/game/version_manifest.json"));
			for (ModelNode vers : launcher_manifest.get("versions").asList()) {
				if (vers.get("id").asString().equals(version)) {
					version_json = ModelNode
							.fromJSONStream(MappingsObtainerUtils.getFileInputStream(vers.get("url").asString()));
				}
			}

		} catch (IOException e) {
			// TODO Auto-generated catch block
			logger.fatal("Failed to download version manifest");
			e.printStackTrace();
		}
		return this.version_json;
	}

	/**
	 * Gets the Maven Pom
	 * @return the pom
	 */
	public McPom getPom() {
		if(this.pom!=null) {
			return pom;
		}else {
			this.pom=new McPom(version,this.getVersionJSON());
			return pom;
		}
	}



	public InputStream getGameInputStream() {
		logger.info("Downloading jar");

		ModelNode subjarnode = this.getVersionJSON().get("downloads");
		String jar_download;
		if (!isPre1() && !isVersionLessThan1_3_12w18a() || getIsSnapShot() && side.equals(MinecraftSide.COMMON_1_3)) {
			String sjars = subjarnode.get("server").get("url").asString();
			String cjars = subjarnode.get("client").get("url").asString();
			if (sjars != null && cjars != null) {
				InputStream cjar = null;
				InputStream sjar = null;
				if(!side.equals(MinecraftSide.SERVER)) {
				cjar = MappingsObtainerUtils.getFileInputStream(cjars);
				}
				
				if(!side.equals(MinecraftSide.CLIENT)) {
				sjar = MappingsObtainerUtils.getFileInputStream(sjars);
				}
				logger.info("Merging Jars");

				if(cjar!=null&&side.equals(MinecraftSide.CLIENT)) {
					return cjar;
				}
				if(sjar!=null&&side.equals(MinecraftSide.SERVER)) {
					return sjar;
				}		
				
				
				if (cjar != null && sjar != null) {
					// Use a ByteArrayOutputStream to capture the output from AssistMerger
					ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
					new AssistMerger(cjar, sjar, byteArrayOutputStream);
					// Convert the ByteArrayOutputStream to a ByteArrayInputStream
					ByteArrayInputStream byteArrayInputStream = new ByteArrayInputStream(
							byteArrayOutputStream.toByteArray());
					try {
						byteArrayOutputStream.close();
						cjar.close();
						sjar.close();
					} catch (IOException e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					}
					return byteArrayInputStream;
				}

			}

		} else {

			if (side.equals(MinecraftSide.SERVER)) {
				jar_download = subjarnode.get("server").get("url").asString();
			} else {
				jar_download = subjarnode.get("client").get("url").asString();
			}

			if (jar_download != null) {
				return MappingsObtainerUtils.getFileInputStream(jar_download);
			} else {
				logger.error("Could not find jar download url");
			}
		}
		return null;
	}

	public boolean isVersionLessThan1_3_12w18a() {
		if(this.isPre1()) {return true;}
		if(this.version.contains(".")) {
		if(this.isNewerThanVersion("1.2.6")) {
			return true;
		}
		}else if (this.getIsSnapShot()){
			if (this.isNewerThanVersion("12w18b")) {
				return true;
			}
		}
		return false;
	}


	public boolean getIsSnapShot() { // Not best way to do this but it is fine for what
		if (version.contains(".")) {
			return false;
		}
		return true;
	}

	// only currently works for point versions OR snapshots but not a snapshot
	// compared to a point version
	public boolean isNewerThanVersion(String versio) {
//Not perfect but its not really like we are usingthis for beta, mainly for just fabric vs legacy fabric intermediary
		String[] verio_split = versio.split("\\.");
		String[] verion_split = version.split("\\.");

		// Add 0s to versions like 1.21 1.20 etc
		if (verio_split.length == 2) {
			String[] ver = new String[3];
			ver[0]=verio_split[0];
			ver[1]=verio_split[1];
			ver[2]="0";
			verio_split = ver;
		}
		if (verion_split.length == 2) {
			String[] ver = new String[3];
			ver[0]=verion_split[0];
			ver[1]=verion_split[1];
			ver[2]="0";
			verion_split = ver;
		}
		if (versio.contains(".") && version.contains(".")) {
			if (verio_split[0].length() > verion_split[0].length()) {
				return true;
			} else if (verio_split[0].length() < verion_split[0].length()) {
				return false;
			}

			if (verio_split[1].length() > verion_split[1].length()) {
				return true;
			} else if (verio_split[1].length() < verion_split[1].length()) {
				return false;
			}

			if (verio_split.length >= 3) {
				if (verion_split.length >= 3) {
					if (verio_split[2].length() > verion_split[2].length()) {// Technically catches pres but thats fine
						return true;
					} else if (verio_split[2].length() < verion_split[2].length()) {
						return false;
					}
				} else {
					return true;
				}
			}
		} else {
			logger.error("Tried to compare a snapshot to release");
		}
		// 使用 String.compare 比较两个版本字符串

		int result = versio.compareTo(version);

		// 如果 version1 大于或等于 version2，则返回 true

		return result >= 0;
	}

	/**
	 * Do not Call. Finds all the known mappings and puts them into inputs the field
	 */
	public void getInput() {
		getDynamicMappings();
		getFabricIntermediary();
		getLegacyFabricIntermediary();
		getSugarCane();
		getFeatureCreepIntermediary();
		getM3LMappings();
		// Babric and barn soon but I am struggling to understand their mapping format
		// and its only for 1 version anyhow so i cant use it to cross reference
		getYarn();
		getSRG();
		getMCP();
		getDuvetIntermediary();
		getHashed();
		getCalamus();
		getFeather();
		getQuilt();
		getSpigot();
		generateCombos();
		// CraftBukkit soon
		// Pigeon Soon
		// blayyke_yarn soon
		// plasma mappings soon
		// chaos mappings soon

	}

	/**
	 * Do not Call. Gets the FeatureCreep Intermediary and puts them in the input
	 * field as featurecreep-intermediary
	 */
	public void getFeatureCreepIntermediary() {
		// TODO Auto-generated method stub
		logger.info("Getting FeatureCreep Intermediary");
		String download_url;
		download_url = "http://asbestosstar.egoism.jp/fci/com/asbestosstar/featurecreep-intermediary/" + version
				+ "/featurecreep-intermediary-" + version + ".pdme";
		InputStream downloadedpdme = MappingsObtainerUtils.getFileInputStream(download_url);

		if (downloadedpdme != null) {
			input.put("featurecreep-intermediary", new PDMEMappings(downloadedpdme));
		} else {
			logger.info(
					"Failed to download FeatureCreep Intermediary. Note that is is not avalible for all versions,especially older ones");
		}
	}

	/**
	 * Do not Call. Gets the DynamicMappings and puts them in the input field as
	 * dynamic-mappings
	 */
	public void getDynamicMappings() {
		// TODO Auto-generated method stub
		logger.info("Getting Dynamic Mappings");
		Map<String, String> locations = new HashMap<String, String>();
		locations.put("16w39c", "https://github.com/FyberOptic/DynamicMappings/raw/master/currentmappings.txt");
		locations.put("16w33a",
				"https://github.com/FyberOptic/DynamicMappings/raw/44954734c7470a3e550cefbbd3ce9542fe41971f/currentmappings.txt");
		locations.put("16w32b",
				"https://github.com/FyberOptic/DynamicMappings/raw/ae0ad7df649adcd8eeca3068085dcbe26c864dcd/currentmappings.txt");
		locations.put("16w32a",
				"https://github.com/FyberOptic/DynamicMappings/raw/d7da453ddb5b0950745e706ff257d99707f27e36/currentmappings.txt");
		locations.put("16w20a",
				"https://github.com/FyberOptic/DynamicMappings/raw/9b1bf17efc5ae09a9902362ec0346bd404b82068/currentmappings.txt");
		locations.put("1.9.4",
				"https://github.com/FyberOptic/DynamicMappings/raw/8ee06f146daa9c3e57167ebdcb80084028639f47/currentmappings.txt");
		locations.put("1.9.3-pre2",
				"https://github.com/FyberOptic/DynamicMappings/blob/f26acccfa6c18f010e79404ac096b9436794a9bc/currentmappings.txt");
		locations.put("15w49a",
				"https://github.com/FyberOptic/DynamicMappings/raw/a1f2281db1c809146d76e26a5c19141583407fe1/currentmappings.txt");
		locations.put("15w47b",
				"https://github.com/FyberOptic/DynamicMappings/raw/8f097575fffb49e2b9e240d50e45569c5adbeddd/currentmappings.txt");
		locations.put("15w34d",
				"https://github.com/FyberOptic/DynamicMappings/blob/a958b1cb9f9dd4adc38ad27531922137daca501f/currentmappings.txt");
//Not all versions but we do not need all versions

		if (locations.containsKey(version)) {
			input.put("dynamic-mappings",
					new DynamicMappingsTXT(MappingsObtainerUtils.getFileInputStream(locations.get(version)))
							.getReverse());// These
			// ones
			// are
			// mapped
			// to
			// obf
			// rather
			// than
			// obf
			// to
			// mapped
		}

	}

	/**
	 * Do not Call. Gets the FabricIntermediary and puts them in the input field as
	 * fabric-intermediary
	 */
	public void getFabricIntermediary() {
		logger.info("Getting Fabric Intermediary");
		String download_url;
		if (is_snapshot) {
			if (isNewerThanVersion("18w43a")) {
				download_url = "https://repo.legacyfabric.net/repository/legacyfabric/net/legacyfabric/v2/intermediary/"
						+ version + "/intermediary-" + version + ".jar";
			} else {
				download_url = "https://maven.fabricmc.net/net/fabricmc/intermediary/" + version + "/intermediary-"
						+ version + ".jar";
			}

		} else {
			if (isNewerThanVersion("1.13.2")) {
				download_url = "https://repo.legacyfabric.net/repository/legacyfabric/net/legacyfabric/v2/intermediary/"
						+ version + "/intermediary-" + version + ".jar";
			} else {
				download_url = "https://maven.fabricmc.net/net/fabricmc/intermediary/" + version + "/intermediary-"
						+ version + ".jar";
			}
		}
		InputStream downloaded_jar = MappingsObtainerUtils.getFileInputStream(download_url); // prolly should have just
																								// used the
		// github but i guess i was high
		if (downloaded_jar != null) {
			try {
				input.put("fabric-intermediary", new Tiny(
						MappingsObtainerUtils.getFileFromJarInputStream(downloaded_jar, "mappings/mappings.tiny")));
			} catch (IOException e) {
				// TODO Auto-generated catch block
				logger.info("Fabric Intermediary not found (common for versions before 1.8) or Failed to download");
				//e.printStackTrace();
				System.out.println(e.getLocalizedMessage());
			}
		}

	}

	/**
	 * Do not Call. Gets the Legacy Fabric Intermediary and puts them in the input
	 * field as legacy-fabric-intermediary
	 */
	public void getLegacyFabricIntermediary() {
		logger.info("Getting Legacy Fabric Intermediary");
		String download_url;
		download_url = "https://repo.legacyfabric.net/repository/legacyfabric/net/legacyfabric/intermediary/" + version
				+ "/intermediary-" + version + ".jar";

		InputStream downloaded_jar = MappingsObtainerUtils.getFileInputStream(download_url); // prolly should have just
																								// used the
		// github but i guess i was high
		if (downloaded_jar != null) {
			try {
				input.put("legacy-fabric-intermediary", new Tiny(
						MappingsObtainerUtils.getFileFromJarInputStream(downloaded_jar, "mappings/mappings.tiny")));
			} catch (IOException e) {
				// TODO Auto-generated catch block
				//e.printStackTrace();
				logger.error("Failed to get mappings from Jar");
				System.out.println(e.getLocalizedMessage());
			}
		} else {
			logger.info(
					"Failed to download Legacy Fabric Intermediary. Note that is is not avalible for versions past 1.14 or most snapshots so if you are doing a newer version this is to be expected");
		}

	}

	/**
	 * Do not Call. Gets the Hashed MojMaps and puts them in the input field as
	 * hashed-mojmap
	 */
	public void getHashed() {
		logger.info("Getting Hashed MojMap");
		String download_url;
		download_url = "https://maven.quiltmc.org/repository/release/org/quiltmc/hashed/" + version + "/hashed-"
				+ version + ".jar";

		InputStream downloaded_jar = MappingsObtainerUtils.getFileInputStream(download_url); // prolly should have just
																								// used the
		// github but i guess i was high
		if (downloaded_jar != null) {
			try {
				input.put("hashed-mojmap", new TinyV2(
						MappingsObtainerUtils.getFileFromJarInputStream(downloaded_jar, "mappings/mappings.tiny")));
			} catch (IOException e) {
				// TODO Auto-generated catch block
				//e.printStackTrace();
				logger.error("Failed to get Hashed Moj mappings from Jar");
				System.out.println(e.getLocalizedMessage());
			}
		} else {
			logger.info(
					"Failed to download Hashed. Note that is is not avalible for versions before 1.14 so if you are doing a newer version this is to be expected");
		}

	}

	/**
	 * Do not Call. Gets the Calamus and puts them in the input field as calamus
	 */
	public void getCalamus() {
		logger.info("Getting Calamus");
		String download_url;
		download_url = "https://maven.ornithemc.net/releases/net/ornithemc/calamus/" + version + "/calamus-" + version
				+ ".jar";

		InputStream downloaded_jar = MappingsObtainerUtils.getFileInputStream(download_url); // prolly should have just
																								// used the
		// github but i guess i was high
		if (downloaded_jar != null) {
			try {
				input.put("calamus", new Tiny(
						MappingsObtainerUtils.getFileFromJarInputStream(downloaded_jar, "mappings/mappings.tiny")));
			} catch (IOException e) {
				// TODO Auto-generated catch block
				//e.printStackTrace();
				logger.error("Failed to get mappings from Calamus Jar");
				System.out.println(e.getLocalizedMessage());

			}
		} else {
			logger.info(
					"Failed to download Calamus. Note that is is not avalible for versions past 1.14 or most snapshots so if you are doing a newer version this is to be expected");
		}
	}

	/**
	 * Do not Call. Gets the DuvetIntermediary and puts them in the input field as
	 * duvet-intermediary
	 */
	public void getDuvetIntermediary() {
		// TODO Auto-generated method stub
		logger.info("Getting Duvet Intermediary");
		String download_url;
		download_url = "https://raw.githubusercontent.com/DuvetMC/old-intermediaries/main/new-intermediaries/" + version
				+ ".tiny";

		InputStream gh = MappingsObtainerUtils.getFileInputStream(download_url); // prolly should have just used the
		// github but i guess i was high
		if (gh != null) {
			input.put("duvet-intermediary", new Tiny(gh));
		} else {
			logger.info(
					"Failed to download Duvet Intermediary. Note that is is not avalible for versions past 1.14 or most snapshots so if you are doing a newer version this is to be expected");
		}
	}

	/**
	 * Do not Call. Gets the Sugarcane/Parchment/MojMap and puts them in the input
	 * field as sugarcane
	 */
	public void getSugarCane() { // Soon actually need to do parchment and then remove the p_'s at the beginning,
									// though tbf the fci format does not really do from param names but rather from
									// param locations so only the output matters
		logger.info("Getting Sugarcane/Parchment/MojMap");
		if (version_json.get("downloads").has("client_mappings")) {
			String uri = version_json.get("downloads").get("client_mappings").get("url").asString();
			input.put("sugarcane", new Proguard(MappingsObtainerUtils.getFileInputStream(uri)).getReverse());
		}

	}

	/**
	 * Do not Call. Gets the M3L and puts them in the input field as m3l-mappings
	 */
	public void getM3LMappings() {
		logger.info("Getting M3L Mappings");
		String download_url;
		if (side.equals(MinecraftSide.SERVER)) {
			download_url = "https://raw.githubusercontent.com/Spartan322/M3L/master/conf/" + version
					+ ".server.mappings";
		} else {
			download_url = "https://raw.githubusercontent.com/Spartan322/M3L/master/conf/" + version
					+ ".client.mappings";
		}

		InputStream stream = MappingsObtainerUtils.getFileInputStream(download_url);
		if (stream != null) {
			input.put("m3l-mappings", new M3LMappings(stream));
		} else {
			logger.info(
					"M3L Mappings not found for version (common on versions other than 1.8.3) or failed to download).");
		}

	}

	/**
	 * Do not Call. Gets the yarn/poml and puts them in the input field as yarn
	 */
	public void getYarn() {
		// TODO Auto-generated method stub
		logger.info("Getting Yarn");

		String intermed;
		String manifest_rul;
		Mappings intmap;
		if (is_snapshot) {
//No legacy yarn for snapshots seems to exist on the manifest i am using so i will skip it for now
			manifest_rul = "https://meta.fabricmc.net/v2/versions/yarn";
			intermed = "fabric-intermediary";

		} else {
			if (isNewerThanVersion("1.13.3")) {
				manifest_rul = "https://meta.legacyfabric.net/v2/versions/yarn";
				intermed = "legacy-fabric-intermediary";
			} else {
				manifest_rul = "https://meta.fabricmc.net/v2/versions/yarn";
				intermed = "fabric-intermediary";
			}
		}
		InputStream metanode = MappingsObtainerUtils.getFileInputStream(manifest_rul);

		if (metanode != null) {
			try {
				ModelNode meta = ModelNode.fromJSONStream(metanode);
				String full_version = null;
				for (ModelNode subnode : meta.asList()) { // Higher builds are generally at top so this is fine
					if (subnode.get("gameVersion").asString().equals(version)) {
						full_version = subnode.get("version").asString();
						break;
					}
				}
				if (full_version != null) {
					String download_url;
					if (intermed.equals("legacy-fabric-intermediary")) {
						download_url = "https://repo.legacyfabric.net/repository/legacyfabric/net/legacyfabric/yarn/"
								+ full_version + "/yarn-" + full_version + "-mergedv2.jar";
						intmap = input.get("legacy-fabric-intermediary");
						InputStream downloaded_jar = MappingsObtainerUtils.getFileInputStream(download_url);
						Mappings yarnfain = new TinyV2(MappingsObtainerUtils.getFileFromJarInputStream(downloaded_jar,
								"mappings/mappings.tiny"));
						input.put("yarn", yarnfain);
					} else if (isNewerThanVersion("1.15.3")) {
						download_url = "https://maven.fabricmc.net/net/fabricmc/yarn/" + full_version + "/yarn-"
								+ full_version + "-v2.jar";
						intmap = input.get("fabric-intermediary");
						InputStream downloaded_jar = MappingsObtainerUtils.getFileInputStream(download_url);
						Mappings yarnfain = new TinyV2(MappingsObtainerUtils.getFileFromJarInputStream(downloaded_jar,
								"mappings/mappings.tiny"), TinyV2.TinyV2SubType.OBF_TO_CLEAN);
						Mappings yarn = new PDMEMappings();
						Mappings.convert(yarnfain, intmap.getReverse(), yarn);
						input.put("yarn", yarn);
					} else {
						download_url = "https://maven.fabricmc.net/net/fabricmc/yarn/" + full_version + "/yarn-"
								+ full_version + "-mergedv2.jar";
						intmap = input.get("fabric-intermediary");
						InputStream downloaded_jar = MappingsObtainerUtils.getFileInputStream(download_url);
						Mappings yarnfain = new TinyV2(MappingsObtainerUtils.getFileFromJarInputStream(downloaded_jar,
								"mappings/mappings.tiny"));
						input.put("yarn", yarnfain);
					}

				} else {
					logger.info("Yarn not found for version");
				}

			} catch (IOException e) {
				// TODO Auto-generated catch block
				//e.printStackTrace();
				logger.info("Error Downloading Yarn Mappings.");
				System.out.println(e.getLocalizedMessage());
			}

		}
	}

	/**
	 * Do not Call. Gets the FeatherMappings and puts them in the input field as
	 * feather
	 */
	public void getFeather() {
		// TODO Auto-generated method stub
		// TODO Auto-generated method stub

		logger.info("Getting Feather");
		String manifest_rul = "https://meta.ornithemc.net/v3/versions/feather/";

		InputStream metanode = MappingsObtainerUtils.getFileInputStream(manifest_rul);

		if (metanode != null) {
			try {
				ModelNode meta = ModelNode.fromJSONStream(metanode);
				String full_version = null;
				for (ModelNode subnode : meta.asList()) { // Higher builds are generally at top so this is fine
					if (subnode.get("gameVersion").asString().equals(version)) {
						full_version = subnode.get("version").asString();
						break;
					}
				}
				if (full_version != null) {
					String download_url;

					download_url = "https://maven.ornithemc.net/releases/net/ornithemc/feather/" + full_version
							+ "/feather-" + full_version + "-mergedv2.jar";
					InputStream downloaded_jar = MappingsObtainerUtils.getFileInputStream(download_url);
					Mappings yarnfain = new TinyV2(
							MappingsObtainerUtils.getFileFromJarInputStream(downloaded_jar, "mappings/mappings.tiny"));
					input.put("feather", yarnfain);

				} else {
					logger.info("Feather not found for version");
				}

			} catch (IOException e) {
				// TODO Auto-generated catch block
				//e.printStackTrace();
				logger.info("Error Downloading Feather Mappings.");
				System.out.println(e.getLocalizedMessage());
			}

		}
	}

	/**
	 * Do not Call. Gets the Quilt and puts them in the input field as quilt
	 */
	public void getQuilt() {
		// TODO Auto-generated method stub
		// TODO Auto-generated method stub

		logger.info("Getting Quilt Mappings");
		String manifest_rul = "https://meta.quiltmc.org/v3/versions/quilt-mappings";

		InputStream metanode = MappingsObtainerUtils.getFileInputStream(manifest_rul);

		if (metanode != null) {
			try {
				ModelNode meta = ModelNode.fromJSONStream(metanode);
				String full_version = null;
				for (ModelNode subnode : meta.asList()) { // Higher builds are generally at top so this is fine
					if (subnode.get("gameVersion").asString().equals(version)) {
						full_version = subnode.get("version").asString();
						break;
					}
				}
				if (full_version != null) {
					String download_url;

					download_url = "https://maven.quiltmc.org/repository/release/org/quiltmc/quilt-mappings/"
							+ full_version + "/quilt-mappings-" + full_version + "-mergedv2.jar";
					InputStream downloaded_jar = MappingsObtainerUtils.getFileInputStream(download_url);
					Mappings yarnfain = new TinyV2(
							MappingsObtainerUtils.getFileFromJarInputStream(downloaded_jar, "mappings/mappings.tiny"));
					input.put("quilt", yarnfain);

				} else {
					logger.info("Quilt Mappings not found for version");
				}

			} catch (IOException e) {
				// TODO Auto-generated catch block
				//e.printStackTrace();
				logger.info("Error Downloading Quilt Mappings.");
				System.out.println(e.getLocalizedMessage());
			}

		}
	}

	/**
	 * Do not Call. Gets the SRG and puts them in the input field as srg
	 */
	public void getSRG() {
		// TODO Auto-generated method stub
		// TODO ones older than 1.12

		logger.info("Getting SRG");
		String tsrg_url = null;
		if (is_snapshot) { // the snapshot situation in MCPConfig is weird but i gotta find a better way to
							// optimise this

			if (isNewerThanVersion("17w47")) {

				switch (version) {
				case "20w14infinite":
					tsrg_url = "https://github.com/MinecraftForge/MCPConfig/raw/master/versions/snapshot/april/20w14infinite/joined.tsrg";
					break;
				case "22w13oneblockatatime":
					tsrg_url = "https://github.com/MinecraftForge/MCPConfig/raw/master/versions/snapshot/april/22w13oneblockatatime/joined.tsrg";
					break;
				case "23w13a_or_b":
					tsrg_url = "https://github.com/MinecraftForge/MCPConfig/blob/master/versions/snapshot/april/23w13a_or_b/joined.tsrg";
					break;
				case "22w03a":
					tsrg_url = "https://github.com/MinecraftForge/MCPConfig/raw/master/versions/snapshot/1.18/22w03a/joined.tsrg";
					break;
				default:
					tsrg_url = "https://github.com/MinecraftForge/MCPConfig/raw/master/versions/snapshot/1.13/"
							+ version + "/joined.tsrg"; // Need too edit this to actually find the actual version not
														// just 1.13
				}
			}

		} else if (!isNewerThanVersion("1.11.2")) {
			if (version.contains("pre") || version.contains("rc")) {
				if (version.contains("1.20.2")) { // has its own folder
					tsrg_url = "https://github.com/MinecraftForge/MCPConfig/raw/master/versions/pre/1.20.2/" + version
							+ "/joined.tsrg";
				} else {
					String substr = version.substring(0, 4);
					tsrg_url = "https://github.com/MinecraftForge/MCPConfig/raw/master/versions/pre/" + substr + "/"
							+ version + "/joined.tsrg";
				}
			} else {
				tsrg_url = "https://github.com/MinecraftForge/MCPConfig/raw/master/versions/release/" + version
						+ "/joined.tsrg";
			}

		} else if (!isNewerThanVersion("1.7.9")) {

			String srg_url = "https://maven.minecraftforge.net/de/oceanlabs/mcp/mcp/" + version + "/mcp-" + version
					+ "-srg.zip";
			InputStream downloaded_jar = MappingsObtainerUtils.getFileInputStream(srg_url);
			try {
				input.put("srg", new SRG(MappingsObtainerUtils.getFileFromJarInputStream(downloaded_jar, "joined.srg"),
						game_jar));
			} catch (IOException e) {
				// TODO Auto-generated catch block
				//e.printStackTrace();
				System.out.println("Error getting SRG mappings");
				System.out.println(e.getLocalizedMessage());

			}

		} // Currently only doing 1.12 and newer
		else if (!isNewerThanVersion("1.7.1")) {
			// 1.7.2 has joined but is not on MC Forge Maven
			String srg_url = "https://ia601701.us.archive.org/view_archive.php?archive=/29/items/minecraftcoderpack/minecraftcoderpack.zip&file=minecraftcoderpack/1.7.2/mcp903.zip";
			InputStream downloaded_jar = MappingsObtainerUtils.getFileInputStream(srg_url);
			try {
				input.put("srg", new SRG(
						MappingsObtainerUtils.getFileFromJarInputStream(downloaded_jar, "conf/joined.srg"), game_jar));
			} catch (IOException e) {
				// TODO Auto-generated catch block
				//e.printStackTrace();
				System.out.println("Problem getting SRG");
				System.out.println(e.getLocalizedMessage());
			}

		} // Stop at 1.7.1 for now

		if (tsrg_url != null) {
			InputStream tsrg = MappingsObtainerUtils.getFileInputStream(tsrg_url);
			if (tsrg != null) {
				if (isNewerThanVersion("1.16.4")) {
					input.put("srg", new TSRG(tsrg, game_jar));
				} else {
					input.put("srg", new TSRG2(tsrg, game_jar));
				}
			} else {
				logger.error("Could not get SRG version");
			}
		} else {
			logger.info("This version does not use MCPConfig");
		}

		// else {
//			manifest_rul = "https://meta.fabricmc.net/v2/versions/yarn";
//			intermed = "fabric-intermediary";
//		}
	}

	/**
	 * Do not Call. Gets the MCP and puts them in the input field as mcp
	 */
	public void getMCP() {
		// TODO Auto-generated method stub
		logger.info("Getting MCP");
		String latest_mcp = null;

		if (version.equals("1.16")) {
			latest_mcp = "20200514";
		} else if (version.equals("1.16.1")) {
			latest_mcp = "20200820";
		} else if (version.equals("1.16.2")) {
			latest_mcp = "20200916";
		} else if (version.equals("1.16.3")) {
			latest_mcp = "20201028";
		} else if (version.equals("1.16.4") || version.equals("1.16.5")) {
			latest_mcp = "20210309";
		} else if (!isNewerThanVersion("1.7.9")) {

			try {
				InputStream stre = MappingsObtainerUtils
						.getFileInputStream("https://maven.minecraftforge.net/de/oceanlabs/mcp/versions.json");
				ModelNode node = ModelNode.fromJSONString(MappingsObtainerUtils.getStringFromInputStream(stre));
				if (node.has(version)) {
					latest_mcp = node.get(version).get("snapshot").get(0).asString();// Snapshot always has but not //
																						// always stable
				}

			} catch (Exception e) {
				// TODO Auto-generated catch block
				//e.printStackTrace();
				System.out.println("Error getting MCP mappings");
				System.out.println(e.getLocalizedMessage());
			}

			if (latest_mcp != null) {
				String dl = "https://files.minecraftforge.net/maven/de/oceanlabs/mcp/mcp_snapshot/" + latest_mcp + "-"
						+ version + "/" + "mcp_snapshot-" + latest_mcp + "-" + version + ".zip";
				InputStream downloaded_jar = MappingsObtainerUtils.getFileInputStream(dl);
				try {
					InputStream fields = MappingsObtainerUtils.getFileFromJarInputStream(downloaded_jar, "fields.csv");
					downloaded_jar.reset();
					InputStream methods = MappingsObtainerUtils.getFileFromJarInputStream(downloaded_jar,
							"methods.csv");
					downloaded_jar.reset();
					InputStream params = MappingsObtainerUtils.getFileFromJarInputStream(downloaded_jar, "params.csv");
					input.put("mcp", new MCPCSVNewer(input.get("srg"), fields, methods, params));
				} catch (IOException e) {
					// TODO Auto-generated catch block
					System.out.println("Problem with getting mcp mappings");
					System.out.println(e.getLocalizedMessage());
				}
			}

		} else if (!isNewerThanVersion("1.7.1")) {// Will do for old versions later its just i dont want to get their
													// MCP location yet cuz i am lazy though the zip parsing is
													// basically the same
			String dl = "https://archive.org/download/minecraftcoderpack/minecraftcoderpack.zip/minecraftcoderpack%2F1.7.2%2Fmcp903.zip";
			InputStream downloaded_jar = MappingsObtainerUtils.getFileInputStream(dl);
			try {
				InputStream fields = MappingsObtainerUtils.getFileFromJarInputStream(downloaded_jar, "conf/fields.csv");
				downloaded_jar.reset();
				InputStream methods = MappingsObtainerUtils.getFileFromJarInputStream(downloaded_jar,
						"conf/methods.csv");
				downloaded_jar.reset();
				InputStream params = MappingsObtainerUtils.getFileFromJarInputStream(downloaded_jar, "conf/params.csv");
				downloaded_jar.reset();
				input.put("mcp", new MCPCSVNewer(input.get("srg"), fields, methods, params));
			} catch (IOException e) {
				// TODO Auto-generated catch block
				System.out.println("Problem getting MCP mappings");
				System.out.println(e.getLocalizedMessage());
				//e.printStackTrace();
			}

		}
	}

	/**
	 * Do not Call. Gets the Spigot and puts them in the input field as spigot
	 */
	public void getSpigot() {
		// TODO Auto-generated method stub
		logger.info("Getting Spigot Mappings");
		String manifest_url = "https://hub.spigotmc.org/versions/" + version + ".json";
		try {
			InputStream manstr = MappingsObtainerUtils.getFileInputStream(manifest_url);
			if (manstr != null) {
				ModelNode manifest = ModelNode.fromJSONStream(manstr);
				String build = manifest.get("refs").get("BuildData").asString();
				String download = "https://hub.spigotmc.org/stash/rest/api/latest/projects/SPIGOT/repos/builddata/archive?at="
						+ build + "&format=zip";
				InputStream dl = MappingsObtainerUtils.getFileInputStream(download);
				InputStream classmap = MappingsObtainerUtils.getFileFromJarInputStream(dl,
						"mappings/bukkit-" + version + "-cl.csrg");
				Mappings out;
				dl.reset();
				InputStream membermap = MappingsObtainerUtils.getFileFromJarInputStream(dl,
						"mappings/bukkit-" + version + "-members.csrg");

				if (classmap != null) {
					if (membermap != null) {
						game_jar.reset();
						out = new CSRG(new ClassesCSRG(classmap), membermap, game_jar);
					} else {
						out = new ClassesCSRG(classmap);
						logger.info("This version of Spigot Maps only has classnames");
					}
					input.put("spigot", out);
				}
			}
		} catch (IOException e) {
			// TODO Auto-generated catch block
			logger.info("No Spigot Mappings for this version");
			System.out.println(e.getLocalizedMessage());
			//e.printStackTrace();
		}

	}

	/**
	 * Do not Call. Gets the ParchSrg and SpigotMoj mappings and puts them in the input map on supported versions
	 */
	public void generateCombos() {

		if(input.containsKey("srg")&&input.containsKey("sugarcane")) {
			if(is_snapshot) {
				generateParchSRG();
			}else if(!isNewerThanVersion("1.16.4") && isNewerThanVersion("1.20.5")) {
				generateParchSRG();
			}

		}



		if(input.containsKey("spigot")&&!isNewerThanVersion("1.18")) {//I dont think they have for snapshots very much
			generateSpigotMoj();
		}

	}
	/**
	 * Do not Call. Gets the  SpigotMoj mappings and puts them in the input map on supported versions as spigotmoj
	 */
	public void generateSpigotMoj() {
		// TODO Auto-generated method stub
		logger.info("Getting SpigotMoj");
		Mappings spigot = input.get("spigot");
		Mappings sugarcane = input.get("sugarcane");
		Mappings spigotmoj = new PDMEMappings();
		spigotmoj.getClasses().putAll(spigot.getClasses());
		spigotmoj.getDefs().putAll(sugarcane.getDefs());
		spigotmoj.getVars().putAll(sugarcane.getVars());
		spigotmoj.getParams().putAll(sugarcane.getParams());//I dont think this is really needed but its fine i guesss
		spigotmoj.parseSubClasses();
		spigotmoj.refreshReverse();
		input.put("spigotmoj", spigotmoj);
	}
	/**
	 * Do not Call. Gets the  ParchSRG mappings and puts them in the input map on supported versions as parchsrg
	 */
	public void generateParchSRG() {
		// TODO Auto-generated method stub
		logger.info("Getting ParchSRG");
		Mappings srg = input.get("srg");
		Mappings sugarcane = input.get("sugarcane");
		Mappings parchsrg = new PDMEMappings();
		parchsrg.getClasses().putAll(sugarcane.getClasses());
		parchsrg.getDefs().putAll(srg.getDefs());
		parchsrg.getVars().putAll(srg.getVars());
		parchsrg.getParams().putAll(sugarcane.getParams());//I dont think this is really needed but its fine i guesss
		parchsrg.parseSubClasses();
		parchsrg.refreshReverse();
		input.put("parchsrg", parchsrg);
	}




	public boolean isPre1() {
		// TODO Auto-generated method stub

		if (version.startsWith("rd-") || version.startsWith("mc-") || version.startsWith("c") || version.startsWith("i")
				|| version.startsWith("0") || version.startsWith("mc-") || version.startsWith("a")
				|| version.startsWith("b")) {
			return true;
		}

		return false;
	}

}
