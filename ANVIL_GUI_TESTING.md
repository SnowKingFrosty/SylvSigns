# Anvil GUI Feature - Testing Guide

## Pre-Test Checklist
- [ ] Deploy SylvSigns.jar to server plugins directory
- [ ] Restart server to load the plugin
- [ ] Verify plugin is loaded: `/plugins`
- [ ] Create a test wayfinding board: `/sylvboard wayfind create test 10 10`
- [ ] Place the board map in an item frame
- [ ] Right-click to open the editor

## Test Cases

### Test 1: Exit Element with Valid Number
**Steps:**
1. Open the wayfinding board editor
2. Press SPACE to open Add Item menu
3. Use W/S to cycle to EXIT type
4. Press SPACE to confirm
5. First anvil opens with title "§eExit #"
6. Edit item name to "14"
7. Press Q to close inventory
8. Second anvil opens with title "§eStreet Name"
9. Edit item name to "5th Avenue"
10. Press Q to close inventory

**Expected Result:**
- Exit element appears on board with text "14 - 5th Avenue"
- Success message: "§aExit added: 14 - 5th Avenue"
- Board saves automatically

**Pass: ☐ | Fail: ☐**

---

### Test 2: Exit Element with Invalid Number (Non-Numeric)
**Steps:**
1. Open the wayfinding board editor
2. Press SPACE to open Add Item menu
3. Use W/S to cycle to EXIT type
4. Press SPACE to confirm
5. First anvil opens with title "§eExit #"
6. Edit item name to "ABC"
7. Press Q to close inventory

**Expected Result:**
- Error message: "§cThat's not a valid number! Try again."
- Anvil re-opens with fresh paper item
- Can retry with valid number

**Pass: ☐ | Fail: ☐**

---

### Test 3: Exit Element with Valid Number and Empty Street
**Steps:**
1. Open the wayfinding board editor
2. Press SPACE to open Add Item menu
3. Use W/S to cycle to EXIT type
4. Press SPACE to confirm
5. First anvil opens
6. Edit item name to "7"
7. Press Q to close inventory
8. Second anvil opens with title "§eStreet Name"
9. Keep default text or enter empty text
10. Press Q to close inventory

**Expected Result:**
- Exit element created (behavior depends on empty string handling)
- Should display on board

**Pass: ☐ | Fail: ☐**

---

### Test 4: Platform Element
**Steps:**
1. Open the wayfinding board editor
2. Press SPACE to open Add Item menu
3. Use W/S to cycle to PLATFORM type
4. Press SPACE to confirm
5. Anvil opens with title "§ePlatform Name"
6. Edit item name to "Platform A"
7. Press Q to close inventory

**Expected Result:**
- Platform element appears on board with text "Platform A"
- Success message: "§aPlatform 'Platform A' added"
- Board saves automatically

**Pass: ☐ | Fail: ☐**

---

### Test 5: Multiple Elements Sequential Creation
**Steps:**
1. Create an EXIT element (14 - Main St)
2. Create a PLATFORM element (Platform 1)
3. Create another EXIT element (5 - Side Ave)
4. Create another PLATFORM element (Platform 2)

**Expected Result:**
- All 4 elements appear on board
- Each has correct data
- All success messages display
- Board saves with all elements

**Pass: ☐ | Fail: ☐**

---

### Test 6: Element Positioning After Creation
**Steps:**
1. Create an exit element via anvil GUI
2. Exit the anvil input process
3. Observe element position on map

**Expected Result:**
- Element appears at default position (50, 50)
- Element can be moved using property editor (W/S adjust, A/D cycle properties)
- Position changes persist

**Pass: ☐ | Fail: ☐**

---

### Test 7: Exit Element Data Format
**Steps:**
1. Create exit with number "42" and street "Broadway"
2. Select the element in editor
3. Observe the display name

**Expected Result:**
- Display shows: "42 - Broadway"
- Exactly this format with dash and space separator
- Data persists when saving board

**Pass: ☐ | Fail: ☐**

---

### Test 8: Anvil GUI Persistence Across Multiple Players
**Steps:**
1. Player A opens anvil GUI for EXIT (doesn't close)
2. Player B joins and also opens anvil GUI for PLATFORM
3. Player A closes their anvil (creates exit)
4. Player B closes their anvil (creates platform)

**Expected Result:**
- Player A's exit element created correctly
- Player B's platform element created correctly
- No conflicts or cross-player interference
- Each player's input tracked independently

**Pass: ☐ | Fail: ☐**

---

### Test 9: Exit Number Edge Cases
**Steps:**
Test with various number formats:
1. Single digit: "5"
2. Multi-digit: "101"
3. With leading zeros: "007"
4. Large number: "9999"

**Expected Result:**
- All numeric values accepted
- Street name anvil opens successfully
- Elements created with entered numbers

**Pass: ☐ | Fail: ☐**

---

### Test 10: Character Support in Names
**Steps:**
1. Create exit with number "1" and street with special chars: "5th @ Park"
2. Create platform with special chars: "Platform A/B"
3. Create exit with numbers: "123 Main St #4"

**Expected Result:**
- All special characters preserved
- Display renders correctly on map
- Data persists through save/load

**Pass: ☐ | Fail: ☐**

---

## Regression Tests

### Test 11: Arrow Element Creation Still Works
**Steps:**
1. Add an ARROW element (should use different input method)
2. Select direction when prompted
3. Element should appear

**Expected Result:**
- Arrow element created successfully
- Uses existing arrow selector (not anvil)
- Appears on board

**Pass: ☐ | Fail: ☐**

---

### Test 12: Line Logo Element Creation Still Works
**Steps:**
1. Add a LINE_LOGO element
2. Select from available logos
3. Element should appear

**Expected Result:**
- Logo element created successfully
- Uses existing logo selector (not anvil)
- Appears on board

**Pass: ☐ | Fail: ☐**

---

## Performance Tests

### Test 13: Response Time
**Steps:**
1. Time from pressing SPACE to anvil GUI appearing
2. Time from closing anvil to element appearing on board
3. Time for board save after element creation

**Expected Result:**
- Anvil opens within 1 second
- Element appears immediately after close
- Board saves within 2 seconds

**Pass: ☐ | Fail: ☐**

---

### Test 14: Multiple Rapid Creations
**Steps:**
1. Create 5 elements rapidly (exit, platform, exit, platform, exit)
2. Observe board and messages

**Expected Result:**
- All 5 elements appear on board
- All success messages display
- No lag or skipped elements
- Board save completes with all 5

**Pass: ☐ | Fail: ☐**

---

## Cleanup After Testing

1. Clear test board elements (if needed for next test)
2. Test save with empty board
3. Verify board loads correctly
4. Document any issues or unexpected behavior

---

## Summary

**Tests Passed: __ / 14**
**Tests Failed: __ / 14**
**Critical Issues: __ **
**Minor Issues: __**

### Notes
```
[Space for tester notes]
```

### Sign-Off
- **Tester Name:** ________________
- **Date:** ________________
- **Status:** ☐ Ready for Production | ☐ Needs Fixes
