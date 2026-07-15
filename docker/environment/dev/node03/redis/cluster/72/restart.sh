#!/bin/bash

bash ./docker-compose.sh config
bash ./docker-compose.sh restart && bash ./docker-compose.sh logs -f --tail 100
