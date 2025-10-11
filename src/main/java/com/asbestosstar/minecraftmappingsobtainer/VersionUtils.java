package com.asbestosstar.minecraftmappingsobtainer;

public class VersionUtils {

	// only currently works for point versions OR snapshots but not a snapshot
	// compared to a point version
	public static boolean isNewerThanVersion(String version, String potentially_newer) {
		// Not perfect but its not really like we are usingthis for beta, mainly for
		// just fabric vs legacy fabric intermediary
		String[] verio_split = potentially_newer.split("\\.");
		String[] verion_split = version.split("\\.");

		// Add 0s to versions like 1.21 1.20 etc
		if (verio_split.length == 2) {
			String[] ver = new String[3];
			ver[0] = verio_split[0];
			ver[1] = verio_split[1];
			ver[2] = "0";
			verio_split = ver;
		}
		if (verion_split.length == 2) {
			String[] ver = new String[3];
			ver[0] = verion_split[0];
			ver[1] = verion_split[1];
			ver[2] = "0";
			verion_split = ver;
		}
		if (potentially_newer.contains(".") && version.contains(".")) {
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
			System.out.println("Tried to compare a snapshot to release");
		}
		// 使用 String.compare 比较两个版本字符串

		int result = potentially_newer.compareTo(version);

		// 如果 version1 大于或等于 version2，则返回 true

		return result >= 0;
	}

	public static boolean getIsSnapShot(String version) { // Not best way to do this but it is fine for what
		if (version.contains(".")) {
			return false;
		}
		return true;
	}

	public static boolean isPre1(String version) {
		// TODO Auto-generated method stub

		if (version.startsWith("rd-") || version.startsWith("mc-") || version.startsWith("c") || version.startsWith("i")
				|| version.startsWith("0") || version.startsWith("mc-") || version.startsWith("a")
				|| version.startsWith("b")) {
			return true;
		}

		return false;
	}

	public static boolean isVersionLessThan1_3_12w30a(String version) {
		if (VersionUtils.isPre1(version)) {
			return true;
		}
		if (version.contains(".")) {
			if (VersionUtils.isNewerThanVersion(version, "1.2.6")) {
				return true;
			}
		} else if (VersionUtils.getIsSnapShot(version)) {
			if (VersionUtils.isNewerThanVersion(version, "12w30")) {//no se si es 30A o B
				return true;
			}
		}
		return false;
	}

}
