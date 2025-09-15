FROM amazoncorretto:17-alpine

ARG var
ENV JAR=${var}

RUN apk upgrade --no-cache \
    && apk add --no-cache bash
    
WORKDIR /root/
COPY ${JAR} /root/lts-svc-events.jar

CMD java -XX:+ExitOnOutOfMemoryError -Xmx2048m -jar /root/lts-svc-events.jar 
