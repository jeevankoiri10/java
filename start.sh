#!/bin/bash

# Colors for output
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

echo -e "${BLUE}================================================${NC}"
echo -e "${GREEN}🚀 Starting AI Image Beautifier App${NC}"
echo -e "${BLUE}================================================${NC}"

# Function to check if emulator is fully booted
wait_for_emulator() {
    echo -e "${YELLOW}⏳ Waiting for emulator to fully boot...${NC}"
    timeout 120 adb wait-for-device
    
    # Wait for boot to complete
    local boot_completed=0
    local counter=0
    while [ $boot_completed -eq 0 ] && [ $counter -lt 60 ]; do
        boot_completed=$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')
        if [ "$boot_completed" = "1" ]; then
            echo -e "${GREEN}✅ Emulator fully booted!${NC}"
            return 0
        fi
        sleep 2
        counter=$((counter + 1))
        echo -ne "${YELLOW}   Booting... ($counter/60)\r${NC}"
    done
    echo -e "${RED}❌ Emulator boot timeout${NC}"
    return 1
}

# Check if emulator is already running
EMULATOR_RUNNING=$(adb devices | grep -E "emulator.*device" | wc -l)

if [ $EMULATOR_RUNNING -eq 0 ]; then
    echo -e "${YELLOW}📱 No emulator detected. Starting emulator...${NC}"
    
    # Start emulator in background with no snapshot load for fresh start
    /home/jeevan-koiri/Android/Sdk/emulator/emulator -avd Medium_Phone_API_36.1 -no-snapshot-load > /dev/null 2>&1 &
    EMULATOR_PID=$!
    
    # Wait for emulator to boot
    if ! wait_for_emulator; then
        echo -e "${RED}Failed to start emulator${NC}"
        exit 1
    fi
    
    # Additional wait for system to stabilize
    sleep 5
else
    echo -e "${GREEN}✅ Emulator already running${NC}"
    
    # Check if app is already installed
    APP_INSTALLED=$(adb shell pm list packages | grep "com.example.myapp" | wc -l)
    if [ $APP_INSTALLED -eq 1 ]; then
        echo -e "${YELLOW}🔄 App already installed, reinstalling...${NC}"
    fi
fi

# Build and install the app
echo -e "${YELLOW}🔨 Building and installing app...${NC}"
./gradlew installDebug --quiet

if [ $? -eq 0 ]; then
    echo -e "${GREEN}✅ Build successful!${NC}"
    
    # Wait a moment before launching
    sleep 1
    
    # Stop app if running
    adb shell am force-stop com.example.myapp > /dev/null 2>&1
    
    # Launch the app
    echo -e "${YELLOW}🚀 Launching app...${NC}"
    adb shell am start -n com.example.myapp/.MainActivity > /dev/null 2>&1
    
    if [ $? -eq 0 ]; then
        echo -e "${GREEN}✅ App launched successfully!${NC}"
        echo -e "${BLUE}================================================${NC}"
        echo -e "${GREEN}🎉 All done! Check your emulator.${NC}"
        echo -e "${BLUE}================================================${NC}"
    else
        echo -e "${RED}❌ Failed to launch app${NC}"
        exit 1
    fi
else
    echo -e "${RED}❌ Build failed!${NC}"
    echo -e "${YELLOW}💡 Tip: Check the error messages above${NC}"
    exit 1
fi
