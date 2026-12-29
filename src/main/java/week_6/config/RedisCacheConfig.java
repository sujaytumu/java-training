package week_6.config;

import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import week_6.dto.ApiDtos.DepartmentResponse;

import java.time.Duration;
import java.util.List;


//how Spring Boot stores and retrieves different types of Java objects in Redis.
@Configuration
public class RedisCacheConfig {

    @Bean
        //connectionFactory connects Spring Boot and Redis.
        //RedisCacheManager manage named caches(Dept,emp)
    RedisCacheManager cacheManager(RedisConnectionFactory connectionFactory) {

        ObjectMapper mapper = new ObjectMapper();//ser/deser

        // Construct JavaType to Explicitly tell Jackson that the cached value is List<DeptResponse>
        // because deptresp didn't store as single obj, stored as List, so construct like this...
        JavaType departmentListType = mapper.getTypeFactory()
                .constructCollectionType(List.class, DepartmentResponse.class);
        //make List for Dept, so collection type is list(class) && inside list deptresp


        // a)Jackson serializer specially for dept
        Jackson2JsonRedisSerializer<List<DepartmentResponse>> departmentSerializer =
                new Jackson2JsonRedisSerializer<>(mapper, departmentListType);

        // b)Default serializer for other caches(Emp...)
        GenericJackson2JsonRedisSerializer defaultSerializer =
                new GenericJackson2JsonRedisSerializer();
        //typeInfo appears as @class

        // a)Special configuration for the departments list.
        RedisCacheConfiguration defaultConfig =
                RedisCacheConfiguration.defaultCacheConfig()
                        .entryTtl(Duration.ofMinutes(5))
                        .computePrefixWith(cacheName -> "week6::" + cacheName + "::")
                        .serializeKeysWith(
                                RedisSerializationContext.SerializationPair
                                        .fromSerializer(new StringRedisSerializer())
                        )
                        .serializeValuesWith(
                                RedisSerializationContext.SerializationPair
                                        .fromSerializer(defaultSerializer)
                        );

        // b)Special configuration for the departments list.
        //does not actually create Redis cache/store dept data,only prepares the configuration.
        RedisCacheConfiguration departmentConfig =
                defaultConfig.serializeValuesWith(
                        //serpair Connects serialization and deserialization
                        RedisSerializationContext.SerializationPair
                                //When storing values for this cache config, use this serializer
                                .fromSerializer(departmentSerializer)
                );

        //rediscachemanager stores dept data/cache exists
        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(defaultConfig)
                .withCacheConfiguration("departments", departmentConfig)//only dept
                .build();


    }
}
