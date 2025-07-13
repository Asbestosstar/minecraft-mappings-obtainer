package com.asbestosstar.minecraftmappingsobtainer;

import java.util.Map.Entry;

import com.asbestosstar.assistremapper.Mappings;
import com.asbestosstar.assistremapper.mappings.PDMEMappings;

public class MappingConverter {

    private final String version;
    final MappingsObtainer client;
    final MappingsObtainer server;

    public MappingConverter(String version) {
        this.version = version;
        this.client = new MappingsObtainer(version, MinecraftSide.CLIENT);
        this.server = new MappingsObtainer(version, MinecraftSide.SERVER);
        client.getVersionJSON();
        server.getVersionJSON();
    }

    public Mappings convertClientToServer() {
        String intermediaryName = selectIntermediary();
        if (intermediaryName == null) return null;

        Mappings clientIntermediary = client.input.get(intermediaryName);
        Mappings serverIntermediary = server.input.get(intermediaryName);

        if (clientIntermediary == null || serverIntermediary == null) {
            System.out.println("Required intermediary mappings not found");
            return null;
        }

        if(clientIntermediary.getReverse()==null) {
        	clientIntermediary.refreshReverse();
        }
        if(clientIntermediary.getReverse().getReverse()==null) {
        	clientIntermediary.getReverse().refreshReverse();
        }
        if(serverIntermediary.getReverse()==null) {
        	serverIntermediary.refreshReverse();
        }
        if(serverIntermediary.getReverse().getReverse()==null) {
        	serverIntermediary.getReverse().refreshReverse();
        }
        
        
        
        Mappings result = new PDMEMappings();
        Mappings.convert(clientIntermediary.getReverse(), serverIntermediary.getReverse(), result);
       
        result.refreshReverse();
        return result.getReverse();
    }

    public Mappings convertServerToClient() {
        String intermediaryName = selectIntermediary();
        if (intermediaryName == null) return null;

        Mappings serverIntermediary = server.input.get(intermediaryName);
        Mappings clientIntermediary = client.input.get(intermediaryName);

        if (serverIntermediary == null || clientIntermediary == null) {
            System.out.println("Required intermediary mappings not found");
            return null;
        }

       
        if(clientIntermediary.getReverse()==null) {
        	clientIntermediary.refreshReverse();
        }
        if(clientIntermediary.getReverse().getReverse()==null) {
        	clientIntermediary.getReverse().refreshReverse();
        }
        if(serverIntermediary.getReverse()==null) {
        	serverIntermediary.refreshReverse();
        }
        if(serverIntermediary.getReverse().getReverse()==null) {
        	serverIntermediary.getReverse().refreshReverse();
        }
        
        
        Mappings result = new PDMEMappings();
        Mappings.convert(serverIntermediary.getReverse() ,  clientIntermediary.getReverse(), result);
        
        result.refreshReverse();
        return result.getReverse();
     }

    public String selectIntermediary() {
        String[] preferredOrder = {
            "fabric-intermediary",
            "legacy-fabric-intermediary",
            "calamus",
            "duvet-intermediary",
            "srg",
            "featurecreep-intermediary"
        };

        for (String candidate : preferredOrder) {
            if (client.input.containsKey(candidate) && server.input.containsKey(candidate)) {
                return candidate;
            }
        }

        System.out.println("No suitable intermediary mapping found");
        return null;
    }
}